import { useEffect, useMemo, useState } from "react";
import { getAdministrativeDivisions } from "../api/administrativeDivisionApi";

let administrativeDivisionCache = null;
let administrativeDivisionPromise = null;

function normalizeName(value) {
  const normalized = String(value || "")
    .trim()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/^(tinh|province|tp\.?|thanh pho|city|quan|district|huyen|thi xa|phuong|ward|xa|commune|thi tran)\s+/i, "")
    .replace(/\s+city$/i, "")
    .replace(/\s+/g, " ");

  if (["hcm", "tp hcm", "tphcm", "sai gon", "saigon"].includes(normalized)) {
    return "ho chi minh";
  }

  return normalized;
}

function mapWard(rawWard, district) {
  return {
    code: String(rawWard?.code ?? ""),
    name: String(rawWard?.name ?? ""),
    districtCode: String(district?.code ?? ""),
    districtName: String(district?.name ?? ""),
  };
}

function mapDistrict(rawDistrict) {
  const district = {
    code: String(rawDistrict?.code ?? ""),
    name: String(rawDistrict?.name ?? ""),
    wards: [],
  };

  district.wards = Array.isArray(rawDistrict?.wards)
    ? rawDistrict.wards
        .map((ward) => mapWard(ward, district))
        .filter((ward) => ward.code && ward.name)
    : [];

  return district;
}

function mapProvince(rawProvince) {
  const districts = Array.isArray(rawProvince?.districts)
    ? rawProvince.districts
        .map(mapDistrict)
        .filter((district) => district.code && district.name)
    : [];

  return {
    code: String(rawProvince?.code ?? ""),
    name: String(rawProvince?.name ?? ""),
    districts,
    wards: districts.flatMap((district) => district.wards),
  };
}

async function fetchAdministrativeDivisions() {
  if (administrativeDivisionCache) {
    return administrativeDivisionCache;
  }

  if (!administrativeDivisionPromise) {
    administrativeDivisionPromise = getAdministrativeDivisions()
      .then((result) => {
        if (!result?.success) {
          throw new Error(result?.message || "Unable to load administrative divisions.");
        }

        const payload = Array.isArray(result.data) ? result.data : [];
        administrativeDivisionCache = payload
          .map(mapProvince)
          .filter((province) => province.code && province.name);
        return administrativeDivisionCache;
      })
      .catch((error) => {
        administrativeDivisionPromise = null;
        throw error;
      });
  }

  return administrativeDivisionPromise;
}

export function useAdministrativeDivisions() {
  const [provinces, setProvinces] = useState(administrativeDivisionCache || []);
  const [loading, setLoading] = useState(!administrativeDivisionCache);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    if (administrativeDivisionCache) {
      setProvinces(administrativeDivisionCache);
      setLoading(false);
      return undefined;
    }

    setLoading(true);
    setError("");

    fetchAdministrativeDivisions()
      .then((items) => {
        if (cancelled) return;
        setProvinces(items);
      })
      .catch(() => {
        if (cancelled) return;
        setError("Unable to load administrative divisions. Please try again.");
        setProvinces([]);
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  const helpers = useMemo(() => {
    const getProvinceByCode = (provinceCode) =>
      provinces.find((province) => province.code === String(provinceCode || "")) || null;

    const getDistrictsByProvinceCode = (provinceCode) =>
      getProvinceByCode(provinceCode)?.districts || [];

    const getDistrictByCode = (provinceCode, districtCode) =>
      getDistrictsByProvinceCode(provinceCode).find(
        (district) => district.code === String(districtCode || "")
      ) || null;

    const getWardsByProvinceCode = (provinceCode) => getProvinceByCode(provinceCode)?.wards || [];

    const getWardsByProvinceAndDistrict = (provinceCode, districtCode) =>
      getWardsByProvinceCode(provinceCode).filter(
        (ward) => ward.districtCode === String(districtCode || "")
      );

    const getWardByCode = (provinceCode, districtOrWardCode, maybeWardCode) => {
      const districtCode = maybeWardCode ? districtOrWardCode : "";
      const wardCode = maybeWardCode ?? districtOrWardCode;
      const wards = maybeWardCode
        ? getWardsByProvinceAndDistrict(provinceCode, districtCode)
        : getWardsByProvinceCode(provinceCode);

      return wards.find((ward) => ward.code === String(wardCode || "")) || null;
    };

    const findProvinceCodeByName = (name) =>
      provinces.find((province) => normalizeName(province.name) === normalizeName(name))?.code || "";

    const findDistrictCodeByName = (provinceCode, name) =>
      getDistrictsByProvinceCode(provinceCode).find(
        (district) => normalizeName(district.name) === normalizeName(name)
      )?.code || "";

    const findWardCodeByName = (provinceCode, districtOrName, nameOrDistrictName, maybeName) => {
      if (maybeName !== undefined) {
        const districtCode = districtOrName;
        const wardName = nameOrDistrictName;

        return getWardsByProvinceAndDistrict(provinceCode, districtCode).find(
          (ward) => normalizeName(ward.name) === normalizeName(wardName)
        )?.code || "";
      }

      const wardName = districtOrName;
      const districtName = nameOrDistrictName;

      const wards = getWardsByProvinceCode(provinceCode);
      const strictMatch = wards.find((ward) => {
        if (normalizeName(ward.name) !== normalizeName(wardName)) {
          return false;
        }

        if (!districtName) {
          return true;
        }

        return normalizeName(ward.districtName) === normalizeName(districtName);
      });

      if (strictMatch?.code) {
        return strictMatch.code;
      }

      return wards.find((ward) => normalizeName(ward.name) === normalizeName(wardName))?.code || "";
    };

    const resolveProvinceName = (provinceCode) => getProvinceByCode(provinceCode)?.name || "";

    const resolveDistrictName = (provinceCode, districtCode) =>
      getDistrictByCode(provinceCode, districtCode)?.name || "";

    const resolveDistrictNameByWardCode = (provinceCode, wardCode) =>
      getWardByCode(provinceCode, wardCode)?.districtName || "";

    const resolveWardName = (provinceCode, districtOrWardCode, maybeWardCode) =>
      getWardByCode(provinceCode, districtOrWardCode, maybeWardCode)?.name || "";

    return {
      getProvinceByCode,
      getDistrictsByProvinceCode,
      getDistrictByCode,
      getWardsByProvinceCode,
      getWardsByProvinceAndDistrict,
      getWardByCode,
      findProvinceCodeByName,
      findDistrictCodeByName,
      findWardCodeByName,
      resolveProvinceName,
      resolveDistrictName,
      resolveDistrictNameByWardCode,
      resolveWardName,
    };
  }, [provinces]);

  return {
    provinces,
    loading,
    error,
    ...helpers,
  };
}
