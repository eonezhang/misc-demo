import type { NavigationNode } from '../model/types';

export interface ColumnOption {
  code: string;
  name: string;
  depth: number;
}

export function flattenColumns(navigation: NavigationNode[]): ColumnOption[] {
  return navigation.flatMap(parent => [
    { code: parent.code, name: parent.name, depth: 0 },
    ...(parent.children ?? []).map(child => ({ code: child.code, name: child.name, depth: 1 })),
  ]);
}

export function findColumnName(navigation: NavigationNode[], columnCode: string): string {
  return flattenColumns(navigation).find(column => column.code === columnCode)?.name ?? columnCode;
}
