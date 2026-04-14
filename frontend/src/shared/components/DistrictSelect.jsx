function renderError(error, errorClassName) {
  return error ? <div className={errorClassName}>{error}</div> : null;
}

export function DistrictSelect({
  id = "district",
  label = "District",
  required = false,
  value = "",
  onChange,
  options = [],
  loading = false,
  disabled = false,
  error = "",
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
            ? "Select a province first"
            : loading
              ? "Loading districts..."
              : !options.length
                ? "No districts available"
                : "Select a district"}
        </option>
        {options.map((district) => (
          <option key={district.code} value={district.code}>
            {district.name}
          </option>
        ))}
      </select>

      {renderError(error, classNames.error)}
    </div>
  );
}
