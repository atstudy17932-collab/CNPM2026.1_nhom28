package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ResidentForm;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResidentServiceTest {

    @Mock
    private ResidentRepository residents;

    @Mock
    private ResidenceHistoryRepository histories;

    @Mock
    private ApartmentService apartments;

    @Mock
    private AuditService audit;

    @InjectMocks
    private ResidentService service;

    @Test
    void create_success_savesResidentHistoryAndAudit() {
        Apartment apt = new Apartment("501", 5, new BigDecimal("80.00"));
        ResidentForm form = new ResidentForm();
        form.setApartmentId(1L);
        form.setFullName(" Trần Thị Bình ");
        form.setIdNumber(" 001234567890 ");
        form.setRelation("Vợ");
        form.setStatus(ResidenceStatus.PERMANENT);
        form.setFromDate(LocalDate.of(2026, 1, 1));

        when(residents.existsByIdNumber("001234567890")).thenReturn(false);
        when(apartments.get(1L)).thenReturn(apt);

        service.create(form);

        verify(residents).save(any(Resident.class));
        verify(histories).save(any(ResidenceHistory.class));
        verify(audit).log("RESIDENT_CREATE", "Trần Thị Bình");
    }

    @Test
    void create_duplicateIdNumber_throwsBusinessException() {
        ResidentForm form = new ResidentForm();
        form.setApartmentId(1L);
        form.setFullName("Trần Thị Bình");
        form.setIdNumber("001234567890");
        form.setStatus(ResidenceStatus.PERMANENT);
        form.setFromDate(LocalDate.of(2026, 1, 1));

        when(residents.existsByIdNumber("001234567890")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(form));
        assertEquals("Số CCCD đã tồn tại.", ex.getMessage());
        verify(residents, never()).save(any());
    }

    @Test
    void create_invalidCccdOrNameWithDigits_throwsBusinessException() {
        ResidentForm badName = new ResidentForm();
        badName.setApartmentId(1L);
        badName.setFullName("Nguyễn Văn 99");
        badName.setStatus(ResidenceStatus.PERMANENT);
        badName.setFromDate(LocalDate.of(2026, 1, 1));
        assertThrows(BusinessException.class, () -> service.create(badName));

        ResidentForm badCccdLetters = new ResidentForm();
        badCccdLetters.setApartmentId(1L);
        badCccdLetters.setFullName("Nguyễn Văn An");
        badCccdLetters.setIdNumber("00123456789A");
        badCccdLetters.setStatus(ResidenceStatus.PERMANENT);
        badCccdLetters.setFromDate(LocalDate.of(2026, 1, 1));
        assertThrows(BusinessException.class, () -> service.create(badCccdLetters));

        ResidentForm badCccdProvince = new ResidentForm();
        badCccdProvince.setApartmentId(1L);
        badCccdProvince.setFullName("Nguyễn Văn An");
        badCccdProvince.setIdNumber("099234567890");
        badCccdProvince.setStatus(ResidenceStatus.PERMANENT);
        badCccdProvince.setFromDate(LocalDate.of(2026, 1, 1));
        assertThrows(BusinessException.class, () -> service.create(badCccdProvince));
    }

    @Test
    void search_sortsOldHouseholdLast_thenApartmentAsc_thenRelationDesc_thenNameDesc() {
        Apartment a501 = new Apartment("501", 5, new BigDecimal("55"));
        Apartment a502 = new Apartment("502", 5, new BigDecimal("68"));

        Resident oldHead501 = makeResident(a501, "Phạm Văn Hiếu", "Chủ hộ cũ");
        Resident oldChild501 = makeResident(a501, "Phạm Minh Quân", "Con (chủ cũ)");
        Resident head501 = makeResident(a501, "Nguyễn Văn An", "Chủ hộ");
        Resident wife501 = makeResident(a501, "Lê Thị Lan", "Vợ");
        Resident childA501 = makeResident(a501, "Nguyễn Anh", "Con");
        Resident childZ501 = makeResident(a501, "Nguyễn Dũng", "Con");
        Resident head502 = makeResident(a502, "Trần Thị Mai", "Chủ hộ");

        when(residents.search("")).thenReturn(List.of(oldHead501, head502, childA501, oldChild501, wife501, childZ501, head501));

        List<Resident> sorted = service.search("");
        assertEquals(List.of(
                "Nguyễn Văn An",  // 501 - Chủ hộ
                "Lê Thị Lan",     // 501 - Vợ
                "Nguyễn Dũng",    // 501 - Con (D > A giảm dần)
                "Nguyễn Anh",     // 501 - Con
                "Trần Thị Mai",   // 502 - Chủ hộ
                "Phạm Văn Hiếu",  // 501 - Chủ hộ cũ (cuối danh sách)
                "Phạm Minh Quân"  // 501 - Con (chủ cũ) (cuối danh sách)
        ), sorted.stream().map(Resident::getFullName).toList());
    }

    @Test
    void changeStatus_keepsOldHistoryAndAddsNew() {
        Resident resident = new Resident();
        resident.setFullName("Trần Thị Bình");
        resident.setStatus(ResidenceStatus.PERMANENT);

        ResidenceHistory oldHistory = new ResidenceHistory();
        oldHistory.setResident(resident);
        oldHistory.setStatus(ResidenceStatus.PERMANENT);
        oldHistory.setFromDate(LocalDate.of(2025, 1, 1));

        LocalDate from = LocalDate.of(2026, 2, 1);
        LocalDate to = LocalDate.of(2026, 5, 1);

        when(residents.findById(1L)).thenReturn(Optional.of(resident));
        when(histories.findByResidentIdAndToDateIsNull(1L)).thenReturn(List.of(oldHistory));

        service.changeStatus(1L, ResidenceStatus.TEMP_ABSENT, from, to, "Công tác");

        assertEquals(from, oldHistory.getToDate());
        assertEquals(ResidenceStatus.TEMP_ABSENT, resident.getStatus());
        verify(histories).save(any(ResidenceHistory.class));
        verify(audit).log("RESIDENCE_CHANGE", "Trần Thị Bình -> TEMP_ABSENT");
    }

    @Test
    void changeStatus_toDateBeforeFromDate_throwsBusinessException() {
        LocalDate from = LocalDate.of(2026, 5, 1);
        LocalDate to = LocalDate.of(2026, 4, 1);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.changeStatus(1L, ResidenceStatus.TEMP_RESIDENT, from, to, ""));
        assertEquals("Ngày kết thúc không được trước ngày bắt đầu.", ex.getMessage());
    }

    private Resident makeResident(Apartment apt, String name, String relation) {
        Resident r = new Resident();
        r.setApartment(apt);
        r.setFullName(name);
        r.setRelation(relation);
        r.setStatus(ResidenceStatus.PERMANENT);
        return r;
    }
}
