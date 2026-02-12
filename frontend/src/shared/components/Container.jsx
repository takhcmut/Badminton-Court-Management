import React from "react";

export function Container({ children, className = "" }) {
  return (
    <div className={className} style={{ maxWidth: 1200, margin: "0 auto" }}>
      {children}
    </div>
  );
}
