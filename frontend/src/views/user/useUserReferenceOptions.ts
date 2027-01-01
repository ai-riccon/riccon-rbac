import { ref } from 'vue';

import { getDeptTree, type DeptTreeNode } from '@/api/dept';
import { getRoles } from '@/api/role';

export interface DeptOption {
  deptId: string;
  deptName: string;
  depth: number;
}

export interface RoleOption {
  roleId: string;
  roleName: string;
}

export type OptionState = 'idle' | 'loading' | 'ready' | 'error' | 'forbidden';

function flattenDept(nodes: DeptTreeNode[], depth = 0, out: DeptOption[] = []): DeptOption[] {
  for (const node of nodes) {
    out.push({ deptId: node.deptId, deptName: node.deptName, depth });
    if (node.children && node.children.length > 0) {
      flattenDept(node.children, depth + 1, out);
    }
  }
  return out;
}

export function useUserReferenceOptions() {
  const deptOptions = ref<DeptOption[]>([]);
  const deptState = ref<OptionState>('idle');
  const roleOptions = ref<RoleOption[]>([]);
  const roleState = ref<OptionState>('idle');

  async function loadDepts(canReadDept: boolean): Promise<void> {
    if (!canReadDept) {
      deptState.value = 'forbidden';
      deptOptions.value = [];
      return;
    }
    deptState.value = 'loading';
    try {
      const result = await getDeptTree();
      deptOptions.value = flattenDept(result.depts);
      deptState.value = 'ready';
    } catch {
      deptOptions.value = [];
      deptState.value = 'error';
    }
  }

  async function loadRoles(canReadRole: boolean): Promise<void> {
    if (!canReadRole) {
      roleState.value = 'forbidden';
      roleOptions.value = [];
      return;
    }
    roleState.value = 'loading';
    try {
      const collected: RoleOption[] = [];
      let pageNum = 1;
      let total = 0;
      do {
        const page = await getRoles({ enableStatus: 'ENABLED', pageNum, pageSize: 200 });
        total = page.total;
        collected.push(...page.list.map((role) => ({ roleId: role.roleId, roleName: role.roleName })));
        pageNum += 1;
      } while (collected.length < total && pageNum <= 5);
      const seen = new Set<string>();
      roleOptions.value = collected.filter((role) => {
        if (seen.has(role.roleId)) {
          return false;
        }
        seen.add(role.roleId);
        return true;
      });
      roleState.value = 'ready';
    } catch {
      roleOptions.value = [];
      roleState.value = 'error';
    }
  }

  return { deptOptions, deptState, roleOptions, roleState, loadDepts, loadRoles };
}
