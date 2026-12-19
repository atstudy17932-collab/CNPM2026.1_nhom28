package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.ApartmentForm;
import com.bluemoon.apartment.dto.ApartmentRow;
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
class ApartmentServiceTest {

    @Mock
    private ApartmentRepository apartments;

    @Mock
    private ApartmentOwnerRepository owners;

    @Mock
    private ResidentRepository residents;

    @Mock
    private ResidenceHistoryRepository histories;

    @Mock
    private AuditService audit;

    @InjectMocks
    private ApartmentService service;

    @Test
    void create_success_savesApartmentOwnerResidentAndAudit() {
        ApartmentForm form = new ApartmentForm();
        form.setCode(" P101 ");
        form.setFloorNo(1);
        form.setArea(new BigDecimal("80.50"));
        form.setOwnerName(" Nguyễn Văn An ");
        form.setPhone("0901234567");
        form.setIdNumber("001090000010");

        when(apartments.existsByCode("P101")).thenReturn(false);
        when(residents.existsByIdNumber("001090000010")).thenReturn(false);
        when(apartments.save(any(Apartment.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(form, "/apartments/avatars/apt.png");

        ArgumentCaptor<Apartment> aptCap = ArgumentCaptor.forClass(Apartment.class);
        verify(apartments).save(aptCap.capture());
        assertEquals("P101", aptCap.getValue().getCode());
        assertEquals(1, aptCap.getValue().getFloorNo());
        assertEquals(new BigDecimal("80.50"), aptCap.getValue().getArea());
        assertEquals("/apartments/avatars/apt.png", aptCap.getValue().getAvatarUrl());
        assertEquals(1, aptCap.getValue().getSafeResidentCount());

        verify(owners).save(any(ApartmentOwner.class));
        ArgumentCaptor<Resident> resCap = ArgumentCaptor.forClass(Resident.class);
        verify(residents).save(resCap.capture());
        assertEquals("Nguyễn Văn An", resCap.getValue().getFullName());
        assertEquals("0901234567", resCap.getValue().getPhone());
        assertEquals("001090000010", resCap.getValue().getIdNumber());
        assertNull(resCap.getValue().getAvatarUrl()); // Ảnh căn hộ KHÔNG đồng bộ ngược sang nhân khẩu
        assertEquals("Chủ hộ", resCap.getValue().getRelation());
        verify(histories).save(any(ResidenceHistory.class));
        verify(audit).log("APARTMENT_CREATE", "P101");
    }

    @Test
    void create_duplicateCode_throwsBusinessException() {
        ApartmentForm form = new ApartmentForm();
        form.setCode("P101");
        form.setFloorNo(1);
        form.setArea(new BigDecimal("80.00"));
        form.setOwnerName("Nguyễn Văn An");

        when(apartments.existsByCode("P101")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(form));
        assertEquals("Số căn hộ đã tồn tại.", ex.getMessage());
        verify(apartments, never()).save(any());
        verify(residents, never()).save(any());
    }

    @Test
    void changeOwner_marksOldOwnerAndOldFamilyMembersAsOldHousehold() {
        Apartment apt = new Apartment("501", 5, new BigDecimal("55.00"));
        apt.setResidentCount(3);
        ApartmentOwner oldOwner = new ApartmentOwner(apt, "Phạm Văn Hiếu", "0900000001", LocalDate.of(2024, 1, 1));
        Resident oldHead = new Resident();
        oldHead.setApartment(apt);
        oldHead.setFullName("Phạm Văn Hiếu");
        oldHead.setRelation("Chủ hộ");

        Resident oldChild = new Resident();
        oldChild.setApartment(apt);
        oldChild.setFullName("Phạm Minh Quân");
        oldChild.setRelation("Con");

        when(apartments.findById(1L)).thenReturn(Optional.of(apt));
        when(owners.findByApartmentIdAndToDateIsNull(1L)).thenReturn(List.of(oldOwner));
        when(residents.findByApartmentId(1L)).thenReturn(List.of(oldHead, oldChild));

        service.changeOwner(1L, " Nguyễn Văn Bình ", "0900000002");

        assertEquals(LocalDate.now(), oldOwner.getToDate());
        assertEquals("Chủ hộ cũ", oldHead.getRelation());
        assertEquals("Con (chủ cũ)", oldChild.getRelation());
        assertEquals(3, apt.getSafeResidentCount()); // Đổi chủ hộ KHÔNG làm thay đổi số nhân khẩu
        verify(owners).save(any(ApartmentOwner.class));
        verify(residents).save(any(Resident.class));
        verify(histories, times(3)).save(any(ResidenceHistory.class));
        verify(audit).log("OWNER_CHANGE", "501 -> Nguyễn Văn Bình");
    }

    @Test
    void changeOwner_blankOrInvalidName_throwsBusinessException() {
        assertThrows(BusinessException.class, () -> service.changeOwner(1L, "   ", "0901234567"));
        assertThrows(BusinessException.class, () -> service.changeOwner(1L, "Nguyễn Văn 123", "0901234567"));
        assertThrows(BusinessException.class, () -> service.changeOwner(1L, "Nguyễn Văn Bình", "12345"));
        verify(owners, never()).save(any());
    }

    @Test
    void search_trimsKeywordAndSortsByApartmentNumberAsc() {
        ApartmentRow r2 = new ApartmentRow(2L, "1001", 10, new BigDecimal("80.00"), "Trần B", "0901234562");
        ApartmentRow r1 = new ApartmentRow(1L, "501", 5, new BigDecimal("55.00"), "Nguyễn A", "0901234561");
        when(apartments.search("01")).thenReturn(List.of(r2, r1));

        List<ApartmentRow> result = service.search("  01  ");
        assertEquals(2, result.size());
        assertEquals("501", result.get(0).code());
        assertEquals("1001", result.get(1).code());
    }
}
