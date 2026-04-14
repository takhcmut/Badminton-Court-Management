function renderError(error, errorClassName) {
  return error ? <div className={errorClassName}>{error}</div> : null;
}

export function WardSelect({
  id = "ward",
  label = "Ward",
  required = false,
  value = "",
  onChange,
  options = [],
  loading = false,
  disabled = false,
  error = "",
  disabledLabel = "Select a province first",
  classNames = {},
}) {
  return (
    <div className={classNames.field}>
      <label className={classNames.label} htmlFor={id}>
        {label} {required ? <span className={classNames.required}>*</span> : null}
      </label>

      <select
        id={id}
        className={classNames.control}
        value={value}
        onChange={onChange}
        disabled={disabled || loading}
      >
        <option value="">
          {disabled
            ? disabledLabel
            : loading
              ? "Loading wards..."
              : !options.length
                ? "No wards available"
                : "Select a ward"}
        </option>
        {options.map((ward) => (
          <option key={ward.code} value={ward.code}>
            {ward.districtName ? `${ward.name} (${ward.districtName})` : ward.name}
          </option>
        ))}
      </select>

      {renderError(error, classNames.error)}
    </div>
  );
}
