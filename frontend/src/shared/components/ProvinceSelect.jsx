function renderError(error, errorClassName) {
  return error ? <div className={errorClassName}>{error}</div> : null;
}

export function ProvinceSelect({
  id = "province",
  label = "Province",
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
          {loading ? "Loading provinces..." : !options.length ? "No provinces available" : "Select a province"}
        </option>
        {options.map((province) => (
          <option key={province.code} value={province.code}>
            {province.name}
          </option>
        ))}
      </select>

      {renderError(error, classNames.error)}
    </div>
  );
}
