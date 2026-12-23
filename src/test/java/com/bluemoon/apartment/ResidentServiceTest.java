package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ResidentForm;
import com.bluemoon.apartment.dto.ResidentUpdateForm;
import com.bluemoon.audit.AuditService;
import com.bluemoon.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
    private ApartmentOwnerRepository owners;

    @Mock
    private ApartmentService apartments;

    @Mock
    private AuditService audit;

    @InjectMocks
    private ResidentService service;

    @Test
    void create_success_savesResidentHistoryAndAudit() {
        Apartment apt = new Apartment("501", 5, new BigDecimal("80.00"));
        apt.setResidentCount(1);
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

        assertEquals(2, apt.getSafeResidentCount());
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

    @Test
    void update_success_updatesFieldsAndAvatar() {
        Apartment a502 = new Apartment("502", 5, new BigDecimal("68.00"));
        Resident existing = new Resident();
        existing.setFullName("Tên Cũ");

        ResidentUpdateForm form = new ResidentUpdateForm();
        form.setApartmentId(2L);
        form.setFullName("Nguyễn Thị Lan");
        form.setPhone("0912345678");
        form.setIdNumber("001200123456");
        form.setRelation("Vợ");

        when(residents.findById(10L)).thenReturn(Optional.of(existing));
        when(residents.existsByIdNumberAndIdNot("001200123456", 10L)).thenReturn(false);
        when(apartments.get(2L)).thenReturn(a502);

        service.update(10L, form, "/apartments/avatars/pic.png");

        assertEquals("Nguyễn Thị Lan", existing.getFullName());
        assertEquals("0912345678", existing.getPhone());
        assertEquals("001200123456", existing.getIdNumber());
        assertEquals("Vợ", existing.getRelation());
        assertEquals("/apartments/avatars/pic.png", existing.getAvatarUrl());
        verify(residents).save(existing);
        verify(audit).log("RESIDENT_UPDATE", "Nguyễn Thị Lan");
    }

    @Test
    void update_duplicateCccdOfAnotherResident_throwsBusinessException() {
        Resident existing = new Resident();
        existing.setFullName("Nguyễn Văn An");

        ResidentUpdateForm form = new ResidentUpdateForm();
        form.setApartmentId(1L);
        form.setFullName("Nguyễn Văn An");
        form.setIdNumber("001200123456");

        when(residents.findById(10L)).thenReturn(Optional.of(existing));
        when(residents.existsByIdNumberAndIdNot("001200123456", 10L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> service.update(10L, form, null));
    }

    @Test
    void update_currentHead_syncsOwnerInfoAndApartmentAvatar() {
        Apartment a502 = new Apartment("502", 5, new BigDecimal("68.00"));
        a502.setId(2L);
        ApartmentOwner owner = new ApartmentOwner(a502, "Chủ Cũ", "0900000000", "001090000002", LocalDate.of(2023, 6, 1));
        Resident existing = new Resident();
        existing.setApartment(a502);
        existing.setFullName("Chủ Cũ");
        existing.setRelation("Chủ hộ");

        ResidentUpdateForm form = new ResidentUpdateForm();
        form.setApartmentId(2L);
        form.setFullName("Nguyễn Thị Lan");
        form.setPhone("0912345678");
        form.setIdNumber("001200123456");
        form.setRelation("Chủ hộ");

        when(residents.findById(10L)).thenReturn(Optional.of(existing));
        when(residents.existsByIdNumberAndIdNot("001200123456", 10L)).thenReturn(false);
        when(apartments.get(2L)).thenReturn(a502);
        when(owners.findByApartmentIdAndToDateIsNull(2L)).thenReturn(List.of(owner));

        service.update(10L, form, "/apartments/avatars/head.png");

        assertEquals("Nguyễn Thị Lan", owner.getOwnerName());
        assertEquals("0912345678", owner.getPhone());
        assertEquals("001200123456", owner.getIdNumber());
        assertEquals("/apartments/avatars/head.png", a502.getAvatarUrl());
        assertEquals("/apartments/avatars/head.png", existing.getAvatarUrl());
    }

    @Test
    void delete_decrementsApartmentResidentCount() {
        Apartment apt = new Apartment("501", 5, new BigDecimal("55.00"));
        apt.setId(1L);
        apt.setResidentCount(3);
        Resident r = makeResident(apt, "Nguyễn Văn C", "Con");

        when(residents.findById(20L)).thenReturn(Optional.of(r));

        service.delete(20L);

        assertEquals(2, apt.getSafeResidentCount());
        verify(histories).deleteByResidentId(20L);
        verify(residents).delete(r);
        verify(audit).log("RESIDENT_DELETE", "Nguyễn Văn C");
    }

    @Test
    void update_movingToAnotherApartment_updatesBothResidentCounts() {
        Apartment a501 = new Apartment("501", 5, new BigDecimal("55.00"));
        a501.setId(1L);
        a501.setResidentCount(3);
        Apartment a502 = new Apartment("502", 5, new BigDecimal("68.00"));
        a502.setId(2L);
        a502.setResidentCount(1);

        Resident existing = makeResident(a501, "Nguyễn Văn C", "Con");
        ResidentUpdateForm form = new ResidentUpdateForm();
        form.setApartmentId(2L);
        form.setFullName("Nguyễn Văn C");
        form.setRelation("Con");

        when(residents.findById(20L)).thenReturn(Optional.of(existing));
        when(apartments.get(2L)).thenReturn(a502);

        service.update(20L, form, null);

        assertEquals(2, a501.getSafeResidentCount());
        assertEquals(2, a502.getSafeResidentCount());
    }

    @Test
    void create_generates6CharAlphanumericResidentCode_andCannotBeChanged() {
        Apartment apt = new Apartment("501", 5, new BigDecimal("55.00"));
        apt.setId(1L);
        ResidentForm form = new ResidentForm();
        form.setApartmentId(1L);
        form.setFullName("Lê Minh Anh");
        form.setRelation("Con");
        form.setStatus(ResidenceStatus.PERMANENT);
        form.setFromDate(LocalDate.of(2026, 1, 1));

        when(apartments.get(1L)).thenReturn(apt);
        when(residents.existsByResidentCode(anyString())).thenReturn(false);

        service.create(form);

        ArgumentCaptor<Resident> cap = ArgumentCaptor.forClass(Resident.class);
        verify(residents).save(cap.capture());
        String code = cap.getValue().getResidentCode();
        assertNotNull(code);
        assertTrue(code.matches("^[a-zA-Z0-9]{6}$"));
        assertThrows(IllegalStateException.class, () -> cap.getValue().setResidentCode("XXXXXX"));
    }

    @Test
    void update_headMovingToAnotherApartmentAsRelative_closesOldOwnerAndKeepsTargetOwnerIntact() {
        Apartment a501 = new Apartment("501", 5, new BigDecimal("55.00"));
        a501.setId(1L);
        a501.setResidentCount(1);
        Apartment a502 = new Apartment("502", 5, new BigDecimal("68.00"));
        a502.setId(2L);
        a502.setResidentCount(1);

        ApartmentOwner owner501 = new ApartmentOwner(a501, "Nguyễn Văn E", "0901111111", "001090000011", LocalDate.of(2024, 1, 1));
        ApartmentOwner owner502 = new ApartmentOwner(a502, "Nguyễn Thị Kim Thoa", "0902222222", "001090000002", LocalDate.of(2023, 6, 1));

        Resident resE = makeResident(a501, "Nguyễn Văn E", "Chủ hộ");
        resE.setResidentCode("Ab12Cd");

        ResidentUpdateForm form = new ResidentUpdateForm();
        form.setApartmentCode("502");
        form.setFullName("Nguyễn Văn E");
        form.setRelation("Cháu");

        when(residents.findById(30L)).thenReturn(Optional.of(resE));
        when(apartments.getByCode("502")).thenReturn(a502);
        when(owners.findByApartmentIdAndToDateIsNull(1L)).thenReturn(List.of(owner501));

        service.update(30L, form, null);

        assertEquals(a502, resE.getApartment());
        assertEquals("Cháu", resE.getRelation());
        assertEquals("Nguyễn Thị Kim Thoa", owner502.getOwnerName()); // Chủ hộ 502 KHÔNG bị ghi đè!
        assertEquals(LocalDate.now(), owner501.getToDate());          // Chủ hộ 501 được đóng lại!
        assertEquals(0, a501.getSafeResidentCount());
        assertEquals(2, a502.getSafeResidentCount());

        ArgumentCaptor<ResidenceHistory> histCap = ArgumentCaptor.forClass(ResidenceHistory.class);
        verify(histories).save(histCap.capture());
        assertTrue(histCap.getValue().getNote().contains("Chuyển căn hộ: 501 → 502"));
        assertTrue(histCap.getValue().getNote().contains("Đổi quan hệ"));
    }

    @Test
    void update_renamingResident_recordsRenameNoteInHistory() {
        Apartment a501 = new Apartment("501", 5, new BigDecimal("55.00"));
        a501.setId(1L);
        Resident existing = makeResident(a501, "Nguyễn Văn E", "Con");

        ResidentUpdateForm form = new ResidentUpdateForm();
        form.setApartmentCode("501");
        form.setFullName("Nguyễn Văn Em");
        form.setRelation("Con");

        when(residents.findById(31L)).thenReturn(Optional.of(existing));
        when(apartments.getByCode("501")).thenReturn(a501);

        service.update(31L, form, null);

        ArgumentCaptor<ResidenceHistory> histCap = ArgumentCaptor.forClass(ResidenceHistory.class);
        verify(histories).save(histCap.capture());
        assertTrue(histCap.getValue().getNote().contains("Đổi họ tên: \"Nguyễn Văn E\" → \"Nguyễn Văn Em\""));
    }

    @Test
    void update_promotingToHeadWhenTargetAlreadyHasOwner_throwsBusinessException() {
        Apartment a502 = new Apartment("502", 5, new BigDecimal("68.00"));
        a502.setId(2L);
        ApartmentOwner owner502 = new ApartmentOwner(a502, "Nguyễn Thị Kim Thoa", "0902222222", null, LocalDate.of(2023, 6, 1));
        Resident existing = makeResident(a502, "Nguyễn Văn B", "Con");

        ResidentUpdateForm form = new ResidentUpdateForm();
        form.setApartmentCode("502");
        form.setFullName("Nguyễn Văn B");
        form.setRelation("Chủ hộ");

        when(residents.findById(32L)).thenReturn(Optional.of(existing));
        when(apartments.getByCode("502")).thenReturn(a502);
        when(owners.findByApartmentIdAndToDateIsNull(2L)).thenReturn(List.of(owner502));

        assertThrows(BusinessException.class, () -> service.update(32L, form, null));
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
