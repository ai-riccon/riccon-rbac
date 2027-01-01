import type { DeptTreeNode } from '@/api/dept';
import type { MenuTreeNode } from '@/api/menu';

export interface PermissionTreeRow {
  node: MenuTreeNode;
  depth: number;
  assignable: boolean;
  reason: string;
  checked: boolean;
}

export interface DeptTreeRow {
  deptId: string;
  parentId: string;
  deptName: string;
  depth: number;
  isRoot: boolean;
}

export function filterPermissionTree(tree: MenuTreeNode[], keyword: string): MenuTreeNode[] {
  const query = keyword.trim().toLowerCase();
  if (!query) {
    return tree;
  }
  const visit = (nodes: MenuTreeNode[]): MenuTreeNode[] => {
    const result: MenuTreeNode[] = [];
    for (const node of nodes) {
      const children = visit(node.children);
      const selfMatch = node.menuName.toLowerCase().includes(query)
        || (node.permissionCode ?? '').toLowerCase().includes(query);
      if (selfMatch || children.length > 0) {
        result.push({ ...node, children });
      }
    }
    return result;
  };
  return visit(tree);
}

export function flattenPermissionTree(
  tree: MenuTreeNode[],
  selectedIds: string[],
  keyword = '',
  isCollapsed?: (node: MenuTreeNode) => boolean,
): PermissionTreeRow[] {
  const selected = new Set(selectedIds);
  const filtered = filterPermissionTree(tree, keyword);
  const rows: PermissionTreeRow[] = [];
  const visit = (nodes: MenuTreeNode[], depth: number, ancestorEnabled: boolean): void => {
    for (const node of nodes) {
      const selfEnabled = node.enableStatus === 'ENABLED';
      const effective = ancestorEnabled && selfEnabled;
      let assignable = false;
      let reason = '';
      if (node.menuType === 'DIRECTORY') {
        reason = '目录不参与授权';
      } else if (!selfEnabled) {
        reason = '已停用，不可分配';
      } else if (!ancestorEnabled) {
        reason = '上级已停用，不可分配';
      } else {
        assignable = true;
      }
      rows.push({
        node,
        depth,
        assignable,
        reason,
        checked: selected.has(node.menuId),
      });
      if (!(isCollapsed && isCollapsed(node))) {
        visit(node.children, depth + 1, effective);
      }
    }
  };
  visit(filtered, 0, true);
  return rows;
}

export function collectAssignableMenuIds(tree: MenuTreeNode[]): string[] {
  return flattenPermissionTree(tree, []).filter((row) => row.assignable).map((row) => row.node.menuId);
}

export function countAssignableMenus(tree: MenuTreeNode[]): number {
  return collectAssignableMenuIds(tree).length;
}

export function pruneSelectedMenuIds(tree: MenuTreeNode[], selectedIds: string[]): string[] {
  const assignable = new Set(collectAssignableMenuIds(tree));
  return Array.from(new Set(selectedIds)).filter((id) => assignable.has(id));
}

function findMenuAncestors(tree: MenuTreeNode[], menuId: string, path: MenuTreeNode[] = []): MenuTreeNode[] {
  for (const node of tree) {
    if (node.menuId === menuId) {
      return path;
    }
    if (node.children.length > 0) {
      const found = findMenuAncestors(node.children, menuId, [...path, node]);
      if (found.length > 0 || node.children.some((child) => child.menuId === menuId)) {
        return found;
      }
    }
  }
  return [];
}

export function toggleSelectedMenuId(
  tree: MenuTreeNode[],
  selectedIds: string[],
  menuId: string,
  checked: boolean,
): string[] {
  const next = new Set(selectedIds);
  if (checked) {
    next.add(menuId);
    for (const ancestor of findMenuAncestors(tree, menuId)) {
      if (ancestor.menuType !== 'DIRECTORY' && ancestor.enableStatus === 'ENABLED') {
        next.add(ancestor.menuId);
      }
    }
  } else {
    next.delete(menuId);
  }
  return Array.from(next).sort((left, right) => Number(left) - Number(right));
}

export function flattenDeptTree(tree: DeptTreeNode[]): DeptTreeRow[] {
  const rows: DeptTreeRow[] = [];
  const visit = (nodes: DeptTreeNode[], depth: number): void => {
    for (const node of nodes) {
      rows.push({
        deptId: node.deptId,
        parentId: node.parentId,
        deptName: node.deptName,
        depth,
        isRoot: node.isRoot,
      });
      visit(node.children, depth + 1);
    }
  };
  visit(tree, 0);
  return rows;
}

export function toggleSelectedDeptId(selectedIds: string[], deptId: string, checked: boolean): string[] {
  const next = new Set(selectedIds);
  if (checked) {
    next.add(deptId);
  } else {
    next.delete(deptId);
  }
  return Array.from(next).sort((left, right) => Number(left) - Number(right));
}

export function deptNamesById(tree: DeptTreeNode[]): Map<string, string> {
  const map = new Map<string, string>();
  for (const row of flattenDeptTree(tree)) {
    map.set(row.deptId, row.deptName);
  }
  return map;
}
