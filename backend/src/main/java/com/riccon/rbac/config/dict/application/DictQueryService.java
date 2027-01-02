package com.riccon.rbac.config.dict.application;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.config.dict.domain.DictEnableStatus;
import com.riccon.rbac.config.dict.domain.DictItem;
import com.riccon.rbac.config.dict.domain.DictItemRepository;
import com.riccon.rbac.config.dict.domain.DictType;
import com.riccon.rbac.config.dict.domain.DictTypeRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 字典查询应用服务：字典类型分页/详情、字典项管理列表（itemLabel 应用层包含筛选键集分批）与按编码读取启用项。
 * 所有读取直接查询 MySQL，不使用缓存，保证状态变更后下一次读取即时反映。
 */
@Service
public class DictQueryService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DictQueryService.class);
    private static final int KEY_SET_BATCH_SIZE = 200;
    private static final long LABEL_SCAN_WARN_THRESHOLD = 10_000L;

    private final DictTypeRepository dictTypeRepository;
    private final DictItemRepository dictItemRepository;

    public DictQueryService(DictTypeRepository dictTypeRepository, DictItemRepository dictItemRepository) {
        this.dictTypeRepository = dictTypeRepository;
        this.dictItemRepository = dictItemRepository;
    }

    /**
     * 字典类型分页查询：按名称/编码精确筛选与状态筛选，创建时间与主键倒序稳定分页。
     */
    @Transactional(readOnly = true)
    public DictTypePageView listDictTypes(
            String dictName, String dictCode, String enableStatusText, Integer pageNum, Integer pageSize) {
        String normalizedName = DictRequestParser.normalizeTypeFilter(
                dictName, DictRequestParser.MAX_TYPE_NAME_LENGTH);
        String normalizedCode = DictRequestParser.normalizeTypeFilter(
                dictCode, DictRequestParser.MAX_TYPE_CODE_LENGTH);
        DictEnableStatus status = DictRequestParser.parseOptionalStatusFilter(enableStatusText);
        int[] paging = DictRequestParser.parsePaging(pageNum, pageSize);
        long total = dictTypeRepository.countActive(normalizedName, normalizedCode, status);
        if (total == 0L) {
            return new DictTypePageView(0L, List.of());
        }
        List<DictType> types = dictTypeRepository.findActivePage(
                normalizedName, normalizedCode, status, paging[2], paging[1]);
        List<DictTypeView> items = types.stream().map(this::toTypeView).toList();
        return new DictTypePageView(total, items);
    }

    /**
     * 查询字典类型详情，类型不存在或已逻辑删除时抛出 100004。
     */
    @Transactional(readOnly = true)
    public DictTypeView getDictTypeDetail(String dictTypeIdText) {
        long dictTypeId = DictRequestParser.parseTypeId(dictTypeIdText);
        DictType type = dictTypeRepository.findActiveById(dictTypeId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        return toTypeView(type);
    }

    /**
     * 字典项管理列表：返回指定类型全部状态字典项，支持 itemLabel 包含与 itemValue 精确筛选。
     */
    @Transactional(readOnly = true)
    public DictItemPageView listDictItems(
            String dictTypeIdText,
            String itemLabelText,
            String itemValueText,
            Integer pageNum,
            Integer pageSize) {
        long dictTypeId = DictRequestParser.parseTypeId(dictTypeIdText);
        String itemLabel = DictRequestParser.normalizeItemLabel(itemLabelText);
        String itemValue = DictRequestParser.normalizeItemValue(itemValueText);
        int[] paging = DictRequestParser.parsePaging(pageNum, pageSize);
        dictTypeRepository.findActiveById(dictTypeId)
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_NOT_FOUND));
        if (itemLabel == null) {
            return listItemsWithoutLabel(dictTypeId, itemValue, paging[2], paging[1]);
        }
        return listItemsWithLabelContains(dictTypeId, itemValue, itemLabel, paging[2], paging[1]);
    }

    private DictItemPageView listItemsWithoutLabel(long dictTypeId, String itemValue, int offset, int pageSize) {
        long total = dictItemRepository.countActiveFiltered(dictTypeId, itemValue);
        if (total == 0L) {
            return new DictItemPageView(0L, List.of());
        }
        List<DictItem> rows = dictItemRepository.findActivePageByType(dictTypeId, itemValue, offset, pageSize);
        return new DictItemPageView(total, rows.stream().map(this::toItemView).toList());
    }

    /**
     * itemLabel 包含筛选：SQL 仅使用索引过滤并按 (display_order, id) 键集每批 LIMIT 200 读取，应用层做包含匹配与计数。
     */
    private DictItemPageView listItemsWithLabelContains(
            long dictTypeId, String itemValue, String itemLabel, int offset, int pageSize) {
        List<DictItem> matched = new ArrayList<>();
        int lastDisplayOrder = 0;
        long lastItemId = 0L;
        long scanned = 0L;
        boolean warned = false;
        while (true) {
            List<DictItem> batch = dictItemRepository.findActiveByTypeAfter(
                    dictTypeId, itemValue, lastDisplayOrder, lastItemId, KEY_SET_BATCH_SIZE);
            if (batch == null || batch.isEmpty()) {
                break;
            }
            scanned += batch.size();
            for (DictItem item : batch) {
                if (item.itemLabel().contains(itemLabel)) {
                    matched.add(item);
                }
            }
            DictItem last = batch.get(batch.size() - 1);
            lastDisplayOrder = last.displayOrder();
            lastItemId = last.id();
            if (!warned && scanned > LABEL_SCAN_WARN_THRESHOLD) {
                LOGGER.warn("P1-ALERT 字典项 itemLabel 筛选扫描行数超过 {}，dictTypeId={} scanned={}",
                        LABEL_SCAN_WARN_THRESHOLD, dictTypeId, scanned);
                warned = true;
            }
            if (batch.size() < KEY_SET_BATCH_SIZE) {
                break;
            }
        }
        long total = matched.size();
        if (offset >= total) {
            return new DictItemPageView(total, List.of());
        }
        int end = Math.min(offset + pageSize, matched.size());
        List<DictItemView> page = matched.subList(offset, end).stream().map(this::toItemView).toList();
        return new DictItemPageView(total, page);
    }

    /**
     * 按字典类型编码读取启用类型下启用字典项，停用或不存在类型返回空列表且不使用缓存。
     */
    @Transactional(readOnly = true)
    public EnabledDictItemPageView getEnabledDictItems(String dictTypeCode, Integer pageNum, Integer pageSize) {
        DictRequestParser.validateTypeCodeNotBlank(dictTypeCode);
        int[] paging = DictRequestParser.parsePaging(pageNum, pageSize);
        DictType type = dictTypeRepository.findActiveByCode(dictTypeCode)
                .filter(found -> found.enableStatus() == DictEnableStatus.ENABLED)
                .orElse(null);
        if (type == null) {
            return new EnabledDictItemPageView(0L, List.of());
        }
        long total = dictItemRepository.countActiveEnabledByType(type.id());
        if (total == 0L) {
            return new EnabledDictItemPageView(0L, List.of());
        }
        List<EnabledDictItemView> items = dictItemRepository
                .findActiveEnabledPageByType(type.id(), paging[2], paging[1])
                .stream()
                .map(item -> new EnabledDictItemView(
                        item.itemValue(), item.itemLabel(), item.displayOrder()))
                .toList();
        return new EnabledDictItemPageView(total, items);
    }

    private DictTypeView toTypeView(DictType type) {
        return new DictTypeView(
                String.valueOf(type.id()),
                type.dictCode(),
                type.dictName(),
                type.enableStatus().label(),
                type.remark(),
                type.version());
    }

    private DictItemView toItemView(DictItem item) {
        return new DictItemView(
                String.valueOf(item.id()),
                String.valueOf(item.dictTypeId()),
                item.itemValue(),
                item.itemLabel(),
                item.displayOrder(),
                item.enableStatus().label(),
                item.version());
    }
}
