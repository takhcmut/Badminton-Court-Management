import { useEffect, useState } from "react";
import { getOwnerCourts } from "../../features/court/api/courtApi";

export function useOwnerCourts({ page = 1, limit = 50 } = {}) {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [items, setItems] = useState([]);

  useEffect(() => {
    let alive = true;

    async function run() {
      try {
        setLoading(true);
        setError("");
        const res = await getOwnerCourts({ page, limit });
        if (!alive) return;
        setItems(res?.data?.items || []);
      } catch (e) {
        if (!alive) return;
        setError(e?.message || "Something went wrong");
      } finally {
        if (!alive) return;
        setLoading(false);
      }
    }

    run();
    return () => {
      alive = false;
    };
  }, [page, limit]);

  return { loading, error, items, setItems };
}
