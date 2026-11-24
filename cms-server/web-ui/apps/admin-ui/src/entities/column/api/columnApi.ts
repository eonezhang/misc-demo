import { baseApi } from '../../../shared/api';
import type { ColumnItem, ColumnPayload } from '../model/types';

interface ColumnTreeNode {
  id: number;
  code: string;
  name: string;
  sortOrder: number;
  enabled: boolean;
  version: number;
  children: ColumnTreeNode[];
}

// Backend returns a nested tree; the UI consumes a flat list with parent fields.
function flattenColumnTree(nodes: ColumnTreeNode[], parent: ColumnTreeNode | null = null): ColumnItem[] {
  return nodes.flatMap(node => [
    {
      id: node.id,
      code: node.code,
      name: node.name,
      parentId: parent?.id ?? null,
      parentCode: parent?.code ?? null,
      sortOrder: node.sortOrder,
      enabled: node.enabled,
      version: node.version,
    },
    ...flattenColumnTree(node.children, node),
  ]);
}

const columnsPath = (siteCode: string) => `/sites/${encodeURIComponent(siteCode)}/columns`;

export const columnApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getColumns: builder.query<ColumnItem[], string>({
      query: columnsPath,
      transformResponse: (data: { items: ColumnTreeNode[] }) => flattenColumnTree(data.items),
      providesTags: ['Column'],
    }),
    createColumn: builder.mutation<ColumnItem, { siteCode: string; payload: ColumnPayload }>({
      query: ({ siteCode, payload }) => ({ url: columnsPath(siteCode), method: 'POST', body: payload }),
      invalidatesTags: ['Column'],
    }),
    updateColumn: builder.mutation<
      ColumnItem,
      { siteCode: string; columnId: number; payload: ColumnPayload & { expectedVersion: number } }
    >({
      query: ({ siteCode, columnId, payload }) => ({
        url: `${columnsPath(siteCode)}/${columnId}`,
        method: 'PUT',
        body: payload,
      }),
      invalidatesTags: ['Column', 'Article'],
    }),
    deleteColumn: builder.mutation<void, { siteCode: string; columnId: number }>({
      query: ({ siteCode, columnId }) => ({ url: `${columnsPath(siteCode)}/${columnId}`, method: 'DELETE' }),
      invalidatesTags: ['Column'],
    }),
  }),
});

export const {
  useGetColumnsQuery,
  useCreateColumnMutation,
  useUpdateColumnMutation,
  useDeleteColumnMutation,
} = columnApi;
