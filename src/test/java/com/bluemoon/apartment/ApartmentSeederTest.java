package com.bluemoon.apartment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentSeederTest {

    @Mock
    private ApartmentRepository apartments;

    @Mock
    private ApartmentOwnerRepository owners;

    @Mock
    private ResidentRepository residents;

    @Mock
    private ResidenceHistoryRepository histories;

    @InjectMocks
    private ApartmentSeeder seeder;

    @Test
    void run_emptyDatabase_seeds15ApartmentsAnd60CompleteResidents() {
        List<Apartment> savedApts = new ArrayList<>();
        List<ApartmentOwner> savedOwners = new ArrayList<>();
        List<Resident> savedResidents = new ArrayList<>();
        List<ResidenceHistory> savedHistories = new ArrayList<>();
        Set<String> usedCodes = new HashSet<>();

        when(apartments.count()).thenReturn(0L);
        when(apartments.save(any(Apartment.class))).thenAnswer(inv -> {
            Apartment a = inv.getArgument(0);
            a.setId((long) (savedApts.size() + 1));
            savedApts.add(a);
            return a;
        });
        when(owners.save(any(ApartmentOwner.class))).thenAnswer(inv -> {
            ApartmentOwner o = inv.getArgument(0);
            savedOwners.add(o);
            return o;
        });
        when(residents.existsByResidentCode(anyString())).thenAnswer(inv -> usedCodes.contains(inv.getArgument(0)));
        when(residents.save(any(Resident.class))).thenAnswer(inv -> {
            Resident r = inv.getArgument(0);
            usedCodes.add(r.getResidentCode());
            savedResidents.add(r);
            return r;
        });
        when(histories.save(any(ResidenceHistory.class))).thenAnswer(inv -> {
            ResidenceHistory h = inv.getArgument(0);
            savedHistories.add(h);
            return h;
        });

        seeder.run();

        assertEquals(15, savedApts.size(), "Phải có đúng 15 căn hộ");
        assertEquals(60, savedResidents.size(), "Phải có đúng 60 cư dân");
        assertTrue(savedOwners.size() >= 17, "Phải có lịch sử đổi chủ hộ");
        assertTrue(savedHistories.size() >= 65, "Phải có lịch sử cư trú đầy đủ");

        for (Apartment a : savedApts) {
            assertNotNull(InputValidator.validateApartmentCode(a.getCode()));
            assertNotNull(a.getFloorNo());
            assertNotNull(a.getArea());
            assertNotNull(a.getAvatarUrl());
            assertFalse(a.getAvatarUrl().isBlank());
            assertTrue(a.getSafeResidentCount() >= 3);
        }

        Set<String> idNumbers = new HashSet<>();
        for (Resident r : savedResidents) {
            assertNotNull(r.getResidentCode());
            assertTrue(r.getResidentCode().matches("^[a-zA-Z0-9]{6}$"));
            assertNotNull(InputValidator.validateFullName(r.getFullName(), "họ tên"));
            String validPhone = InputValidator.validatePhone(r.getPhone());
            assertNotNull(validPhone, "SĐT không được trống: " + r.getFullName());
            String validId = InputValidator.validateIdNumber(r.getIdNumber());
            assertNotNull(validId, "CCCD không được trống: " + r.getFullName());
            assertTrue(idNumbers.add(validId), "CCCD bị trùng: " + validId);
            assertNotNull(r.getRelation());
            assertFalse(r.getRelation().isBlank());
            assertNotNull(r.getStatus());
            assertNotNull(r.getAvatarUrl());
            assertFalse(r.getAvatarUrl().isBlank());
        }

        for (ResidenceHistory h : savedHistories) {
            assertNotNull(h.getStatus());
            assertNotNull(h.getFromDate());
            assertNotNull(h.getNote());
            assertFalse(h.getNote().isBlank());
        }
    }
}
