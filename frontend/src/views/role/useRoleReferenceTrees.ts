import { ref } from 'vue';

import { getDeptTree, type DeptTreeNode } from '@/api/dept';
import { isBusinessError } from '@/api/http';
import { getMenuTree, type MenuTreeNode } from '@/api/menu';

export function useRoleReferenceTrees() {
  const menuTree = ref<MenuTreeNode[]>([]);
  const menuLoading = ref(false);
  const menuError = ref(false);
  const menuErrorCode = ref<number | null>(null);
  const deptTree = ref<DeptTreeNode[]>([]);
  const deptLoading = ref(false);
  const deptError = ref(false);
  const deptErrorCode = ref<number | null>(null);

  async function loadMenuTree(): Promise<void> {
    menuLoading.value = true;
    menuError.value = false;
    menuErrorCode.value = null;
    try {
      const result = await getMenuTree();
      menuTree.value = result.menus;
    } catch (error) {
      menuTree.value = [];
      menuError.value = true;
      menuErrorCode.value = isBusinessError(error) ? error.code : -1;
    } finally {
      menuLoading.value = false;
    }
  }

  async function loadDeptTree(): Promise<void> {
    deptLoading.value = true;
    deptError.value = false;
    deptErrorCode.value = null;
    try {
      const result = await getDeptTree();
      deptTree.value = result.depts;
    } catch (error) {
      deptTree.value = [];
      deptError.value = true;
      deptErrorCode.value = isBusinessError(error) ? error.code : -1;
    } finally {
      deptLoading.value = false;
    }
  }

  async function loadReferenceTrees(): Promise<void> {
    await Promise.all([loadMenuTree(), loadDeptTree()]);
  }

  return {
    menuTree,
    menuLoading,
    menuError,
    menuErrorCode,
    deptTree,
    deptLoading,
    deptError,
    deptErrorCode,
    loadMenuTree,
    loadDeptTree,
    loadReferenceTrees,
  };
}
