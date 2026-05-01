import { ShieldCheck } from "lucide-react";
import styles from "./ReviewModules.module.css";

function getInitial(name) {
  return String(name || "U").trim().charAt(0).toUpperCase();
}

function formatDate(value) {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" });
}

export function ReviewReplyThread({ replies = [], ownerReply }) {
  if (!ownerReply && replies.length === 0) return null;
  const ownerLabel = ownerReply?.attributionLabel || "Owner response";

  return (
    <>
      {ownerReply ? (
        <div className={styles.ownerReply}>
          <div className={styles.ownerReplyTitle}>
            <ShieldCheck size={16} />
            {ownerLabel}
            <span className={styles.muted}>- {formatDate(ownerReply.createdAt)}</span>
          </div>
          <div>{ownerReply.message}</div>
        </div>
      ) : null}

      {replies.length ? (
        <div className={styles.replyThread}>
          {replies.map((reply) => (
            <div key={reply.id} className={styles.replyBox}>
              <div className={styles.replyHeader}>
                <span className={styles.avatar}>{getInitial(reply.userName)}</span>
                <div>
                  <div className={styles.reviewerName}>{reply.userName || "Player"}</div>
                  <div className={styles.muted}>{formatDate(reply.createdAt)}</div>
                </div>
              </div>
              <p className={styles.replyText}>{reply.message}</p>
            </div>
          ))}
        </div>
      ) : null}
    </>
  );
}
