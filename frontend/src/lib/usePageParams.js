import { useCallback, useMemo } from "react";
import { useSearchParams } from "react-router-dom";

const DEFAULTS = { page: 0, size: 20, sort: "", search: "" };

// Non-negative integer from a string, else the fallback
function toInt(value, fallback, min = 0) {
    const n = Number.parseInt(value, 10);
    return Number.isInteger(n) && n >= min ? n : fallback;
}

// Keeps list state (page, size, sort, search) in the URL query string:
//   /pos?page=2&size=10&sort=name,asc&search=dhaka
// Matches the backend: page is 0-based, sort is "field,asc|desc".
// Values equal to the defaults are left out of the URL to keep it short.
export function usePageParams(defaults = {}) {
    const base = { ...DEFAULTS, ...defaults };
    const [searchParams, setSearchParams] = useSearchParams();

    const page = toInt(searchParams.get("page"), base.page);
    const size = toInt(searchParams.get("size"), base.size, 1);
    const sort = searchParams.get("sort") ?? base.sort;
    const search = searchParams.get("search") ?? base.search;

    // Merge `changes` into the URL. Empty / default values are removed.
    // `replace` swaps the history entry instead of adding one (used while typing).
    const update = useCallback(
        (changes, { replace = false } = {}) => {
            setSearchParams(
                (prev) => {
                    const next = new URLSearchParams(prev);
                    for (const [key, value] of Object.entries(changes)) {
                        const isEmpty = value === "" || value == null;
                        const isDefault = key in base && value === base[key];
                        if (isEmpty || isDefault) next.delete(key);
                        else next.set(key, String(value));
                    }
                    return next;
                },
                { replace }
            );
        },
        // eslint-disable-next-line react-hooks/exhaustive-deps
        [setSearchParams, base.page, base.size, base.sort, base.search]
    );

    // Changing size, sort or search can make the current page meaningless -> back to page 0.
    const setPage = useCallback((p) => update({ page: p }), [update]);
    const setSize = useCallback((s) => update({ size: s, page: 0 }), [update]);
    const setSort = useCallback((s) => update({ sort: s, page: 0 }), [update]);
    const setSearch = useCallback(
        (s) => update({ search: s, page: 0 }, { replace: true }),
        [update]
    );

    // Other filters later (district, status ...): read with searchParams, write with setFilter.
    const setFilter = useCallback(
        (key, value) => update({ [key]: value, page: 0 }),
        [update]
    );

    const clear = useCallback(() => setSearchParams({}), [setSearchParams]);

    return useMemo(
        () => ({
            page,
            size,
            sort,
            search,
            searchParams,
            setPage,
            setSize,
            setSort,
            setSearch,
            setFilter,
            clear,
        }),
        [page, size, sort, search, searchParams, setPage, setSize, setSort, setSearch, setFilter, clear]
    );
}
