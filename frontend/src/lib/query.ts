import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { api, ApiError } from './api';

export const useApi = <T>(path: string, enabled = true) =>
  useQuery({ queryKey: [path], queryFn: () => api.get<T>(path), enabled });

/** A change on the server. All shown data is loaded again, because one change often affects several modules. */
export function useAction<V = void, R = void>(action: (value: V) => Promise<R>, success?: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: action,
    onSuccess: () => {
      if (success) toast.success(success);
    },
    onError: (error) => {
      // Field errors are shown next to their fields
      if (!(error instanceof ApiError) || error.code !== 'VALIDATION_FAILED') toast.error(error.message);
    },
    // Also after a failure: a conflict means the data on the screen is out of date
    onSettled: () => client.invalidateQueries(),
  });
}
