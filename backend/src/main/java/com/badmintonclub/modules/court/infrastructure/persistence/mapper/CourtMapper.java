package com.badmintonclub.modules.court.infrastructure.persistence.mapper;

import com.badmintonclub.common.request.CourtRequest;
import com.badmintonclub.common.response.CourtResponse;
import com.badmintonclub.modules.court.domain.model.CourtScheduleInput;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;

public class CourtMapper {

    public static Court toEntity(CourtRequest courtRequest) {
        Court court = new Court();
        court.setOwnerUserId(courtRequest.getOwnerUserId());
        court.setName(courtRequest.getName());
        court.setAddressLine(courtRequest.getAddressLine());
        court.setWard(courtRequest.getWard());
        court.setWardCode(courtRequest.getWardCode());
        court.setDistrict(courtRequest.getDistrict());
        court.setDistrictCode(courtRequest.getDistrictCode());
        court.setCity(courtRequest.getCity());
        court.setProvinceCode(courtRequest.getProvinceCode());
        court.setLatitude(courtRequest.getLatitude());
        court.setLongitude(courtRequest.getLongitude());
        court.setHourlyRate(courtRequest.getHourlyRate());
        court.setAmenities(courtRequest.getAmenities());
        court.setIsPublic(courtRequest.getIsPublic());
        court.setStatus(courtRequest.getStatus());
        court.setPhotos(courtRequest.getPhotos());
		CourtScheduleInput sch = new CourtScheduleInput();
		sch.setOpenTime(courtRequest.getOpenTime());
		sch.setCloseTime(courtRequest.getCloseTime());
		court.setSchedule(sch);
        return court;
    }

    public static CourtResponse toResponse(Court court) {
        CourtResponse courtResponse = new CourtResponse();
        courtResponse.setId(court.getId());
        courtResponse.setOwnerUserId(court.getOwnerUserId());
        courtResponse.setName(court.getName());
        courtResponse.setAddressLine(court.getAddressLine());
        courtResponse.setWard(court.getWard());
        courtResponse.setWardCode(court.getWardCode());
        courtResponse.setDistrict(court.getDistrict());
        courtResponse.setDistrictCode(court.getDistrictCode());
        courtResponse.setCity(court.getCity());
        courtResponse.setProvinceCode(court.getProvinceCode());
        courtResponse.setLatitude(court.getLatitude());
        courtResponse.setLongitude(court.getLongitude());
        courtResponse.setHourlyRate(court.getHourlyRate());
        courtResponse.setAmenities(court.getAmenities());
        courtResponse.setIsPublic(court.getIsPublic());
        courtResponse.setStatus(court.getStatus());
        courtResponse.setCreatedAt(court.getCreatedAt());
        courtResponse.setUpdatedAt(court.getUpdatedAt());
        courtResponse.setDeletedAt(court.getDeletedAt());

        return courtResponse;
    }
}
