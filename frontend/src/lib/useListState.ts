import { useSearchParams } from 'react-router';

/** Search, filters, page and sort of a list live in the address, so they survive a reload and can be shared. */
export function useListState(defaultSort: string) {
  const [params, setParams] = useSearchParams();
  const get = (key: string) => params.get(key) ?? '';
  const set = (key: string, value: string) =>
    setParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (value) next.set(key, value);
        else next.delete(key);
        if (key !== 'page') next.delete('page');
        return next;
      },
      { replace: true },
    );
  return {
    get,
    set,
    page: Number(params.get('page') ?? 0),
    sort: params.get('sort') ?? defaultSort,
  };
}
