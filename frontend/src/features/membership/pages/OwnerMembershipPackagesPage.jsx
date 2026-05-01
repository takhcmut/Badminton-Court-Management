import { useEffect, useState } from "react";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import {
  createOwnerMembershipPackage,
  deleteOwnerMembershipPackage,
  getOwnerMembershipPackages,
} from "../api/membershipPackageApi";
import styles from "../../event/pages/EventPages.module.css";

const EMPTY_FORM = {
  name: "",
  description: "",
  price: "",
  durationDays: 30,
  discountPercent: 5,
};

function formatPrice(value) {
  return `${Number(value || 0).toLocaleString("vi-VN")} VND`;
}

export function OwnerMembershipPackagesPage() {
  const [packages, setPackages] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [busy, setBusy] = useState(false);
  const [busyPackageId, setBusyPackageId] = useState(null);
  const [error, setError] = useState("");
  const [deleteError, setDeleteError] = useState("");

  const load = async () => {
    const result = await getOwnerMembershipPackages();
    setPackages(result.data || []);
    setError(result.success ? "" : result.message || "Could not load packages");
  };

  const deletePackage = async (packageId) => {
    setBusyPackageId(packageId);
    setDeleteError("");
    const result = await deleteOwnerMembershipPackage(packageId);
    setBusyPackageId(null);
    if (!result.success) {
      setDeleteError(result.message || "Could not delete package");
      return;
    }
    setDeleteError("");
    await load();
  };

  useEffect(() => {
    let ignore = false;
    getOwnerMembershipPackages().then((result) => {
      if (ignore) return;
      setPackages(result.data || []);
      setError(result.success ? "" : result.message || "Could not load packages");
    });
    return () => {
      ignore = true;
    };
  }, []);

  const setField = (field, value) => {
    setForm((current) => ({ ...current, [field]: value }));
  };

  const submit = async (event) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    setDeleteError("");
    const result = await createOwnerMembershipPackage({
      name: form.name,
      description: form.description,
      price: Number(form.price || 0),
      durationDays: Number(form.durationDays || 0),
      discountPercent: Number(form.discountPercent || 0),
    });
    setBusy(false);
    if (!result.success) {
      setError(result.message || "Could not create package");
      return;
    }
    setForm(EMPTY_FORM);
    await load();
  };

  return (
    <div className={styles.page}>
      <CourtHeader />
      <main className={`${styles.main} ${styles.narrowMain}`}>
        <h1 className={styles.pageTitle}>Membership Packages</h1>
        <p className={styles.subtitle}>Create packages players can subscribe to for booking discounts.</p>
        {error ? <p className={styles.error}>{error}</p> : null}

        <form className={styles.formPanel} onSubmit={submit}>
          <label className={styles.field}>
            <span className={styles.label}>Package Name</span>
            <input className={styles.input} value={form.name} onChange={(e) => setField("name", e.target.value)} required />
          </label>
          <label className={styles.field}>
            <span className={styles.label}>Description</span>
            <textarea className={styles.textarea} value={form.description} onChange={(e) => setField("description", e.target.value)} />
          </label>
          <div className={styles.formGrid}>
            <label className={styles.field}>
              <span className={styles.label}>Price (VND)</span>
              <input className={styles.input} type="number" min="0" value={form.price} onChange={(e) => setField("price", e.target.value)} required />
            </label>
            <label className={styles.field}>
              <span className={styles.label}>Duration (days)</span>
              <input className={styles.input} type="number" min="1" value={form.durationDays} onChange={(e) => setField("durationDays", e.target.value)} required />
            </label>
          </div>
          <label className={styles.field}>
            <span className={styles.label}>Booking Discount (%)</span>
            <input className={styles.input} type="number" min="0" max="100" value={form.discountPercent} onChange={(e) => setField("discountPercent", e.target.value)} required />
          </label>
          <button className={styles.primaryButton} type="submit" disabled={busy}>
            {busy ? "Creating..." : "Create Package"}
          </button>
        </form>

        <section className={styles.panel} style={{ marginTop: 24 }}>
          <h2 className={styles.sectionTitle}>Created Packages</h2>
          {deleteError ? <p className={styles.error} role="alert">{deleteError}</p> : null}
          <div className={styles.participantList}>
            {packages.map((item) => (
              <div className={styles.participantRow} key={item.id}>
                <div className={styles.participantBody}>
                  <strong>{item.name}</strong>
                  <span className={styles.smallMeta}>
                    {formatPrice(item.price)} - {item.durationDays} days - {item.discountPercent}% discount
                  </span>
                </div>
                <button
                  type="button"
                  className={styles.secondaryButton}
                  onClick={() => deletePackage(item.id)}
                  disabled={busyPackageId === item.id}
                >
                  {busyPackageId === item.id ? "Deleting..." : "Delete"}
                </button>
              </div>
            ))}
          </div>
        </section>
      </main>
      <CourtFooter />
    </div>
  );
}
