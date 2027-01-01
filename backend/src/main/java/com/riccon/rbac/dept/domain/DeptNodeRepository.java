package com.riccon.rbac.dept.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * dept_node 表领域仓储接口，屏蔽持久化实现细节，仅暴露领域对象与基础类型。
 */
public interface DeptNodeRepository {

    /**
     * 查询全部未删除部门节点。
     *
     * @return 未删除部门节点列表，无数据返回空列表
     */
    List<DeptNode> findAllActive();

    /**
     * 在当前事务内以当前读锁定并返回全部未删除部门节点，用于持有根部门锁后的结构变更校验。
     *
     * @return 最新已提交的未删除部门节点列表
     */
    List<DeptNode> findAllActiveForUpdate();

    /**
     * 按主键查询未删除部门节点。
     *
     * @param deptId 部门标识
     * @return 存在的部门节点
     */
    Optional<DeptNode> findById(long deptId);

    /**
     * 查询当前未删除根部门节点。
     *
     * @return 根部门节点；不存在时为空
     */
    Optional<DeptNode> findRoot();

    /**
     * 对根部门锚点行加悲观行锁并查询当前根部门，用于串行化部门树结构写操作与根部门初始化并发。
     * 锁范围为根部门单行（事务提交/回滚释放），调用方须处于数据库事务中。
     *
     * @return 根部门节点；不存在时为空
     */
    Optional<DeptNode> lockRootForUpdate();

    /**
     * 新增部门节点并返回数据库生成的主键。
     *
     * @param node 待新增节点（id 可为 0，createTime 作为写入的创建时间与更新时间）
     * @return 新主键
     */
    long insert(DeptNode node);

    /**
     * 按主键与版本号乐观锁更新部门字段，成功后版本加 1。
     *
     * @return 影响行数为 1 返回 true
     */
    boolean updateInfo(
            long deptId,
            int expectedVersion,
            long parentId,
            String deptName,
            int displayOrder,
            String remark,
            LocalDateTime updateTime);

    /**
     * 按主键与版本号乐观锁逻辑删除部门，写入 is_deleted=1、delete_token=id 且版本加 1。
     *
     * @return 影响行数为 1 返回 true
     */
    boolean logicalDelete(long deptId, int expectedVersion, LocalDateTime updateTime);
}
