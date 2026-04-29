import { useState } from "react";
import { MessageCircle } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { getCurrentUserId } from "../../auth/utils/authStorage";
import { addReviewReply } from "../api/reviewApi";
import styles from "./ReviewModules.module.css";

export function ReviewReplyComposer({ reviewId, onReply }) {
  const navigate = useNavigate();
  const { loggedIn, user } = useAuthSession();
  const [message, setMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  const handleSubmit = async () => {
    if (!loggedIn) {
      navigate("/login");
      return;
    }

    setSubmitting(true);
    setError("");

    const result = await addReviewReply(reviewId, {
      userId: getCurrentUserId(),
      user,
      message,
    });

    setSubmitting(false);

    if (!result?.success) {
      setError(result?.message || "Unable to post reply.");
      return;
    }

    setMessage("");
    onReply?.(result.data);
  };

  if (!loggedIn) {
    return (
      <div className={styles.composer}>
        <button type="button" className={styles.secondaryButton} onClick={() => navigate("/login")}>
          <MessageCircle size={16} />
          Log in to reply
        </button>
      </div>
    );
  }

  return (
    <div className={styles.composer}>
      <textarea
        className={styles.textarea}
        value={message}
        onChange={(event) => setMessage(event.target.value)}
        rows={3}
        placeholder="Write a thoughtful reply..."
      />
      {error ? <div className={`${styles.alert} ${styles.alertError}`}>{error}</div> : null}
      <div className={styles.formActions}>
        <span className={styles.muted}>Replies do not change the review rating.</span>
        <button
          type="button"
          className={styles.primaryButton}
          disabled={submitting || !message.trim()}
          onClick={handleSubmit}
        >
          {submitting ? "Posting..." : "Post reply"}
        </button>
      </div>
    </div>
  );
}
