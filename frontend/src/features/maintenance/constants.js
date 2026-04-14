export const ISSUE_TYPE_OPTIONS = [
  "Equipment",
  "Court Surface",
  "Lighting",
  "Cleanliness",
  "Safety",
  "Amenities",
  "Other",
];

export const SEVERITY_OPTIONS = [
  {
    value: "LOW",
    label: "Low",
    hint: "Minor issue",
  },
  {
    value: "MEDIUM",
    label: "Medium",
    hint: "Needs attention",
  },
  {
    value: "HIGH",
    label: "High",
    hint: "Urgent",
  },
];

export const REPORT_STATUS_OPTIONS = [
  { value: "", label: "All statuses" },
  { value: "PENDING", label: "Pending" },
  { value: "IN_REVIEW", label: "In Review" },
  { value: "RESOLVED", label: "Resolved" },
];

export const REPORT_SEVERITY_OPTIONS = [
  { value: "", label: "All severity" },
  { value: "LOW", label: "Low" },
  { value: "MEDIUM", label: "Medium" },
  { value: "HIGH", label: "High" },
];
