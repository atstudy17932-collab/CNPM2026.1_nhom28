package com.bluemoon.apartment;

import com.bluemoon.apartment.dto.PageResult;
import com.bluemoon.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class InputValidatorAndPaginationTest {

    @Test
    void validateIdNumber_acceptsValid12DigitVietnameseCccd() {
        assertEquals("001090000001", InputValidator.validateIdNumber(" 001090000001 "));
        assertEquals("096201123456", InputValidator.validateIdNumber("096201123456"));
        assertNull(InputValidator.validateIdNumber("   "));
    }

    @Test
    void validateIdNumber_rejectsInvalidLengthLettersOrProvince() {
        assertThrows(BusinessException.class, () -> InputValidator.validateIdNumber("00109000001"));      // 11 digits
        assertThrows(BusinessException.class, () -> InputValidator.validateIdNumber("0010900000012"));    // 13 digits
        assertThrows(BusinessException.class, () -> InputValidator.validateIdNumber("00109000000A"));     // contains letter
        assertThrows(BusinessException.class, () -> InputValidator.validateIdNumber("000090000001"));     // province 000
        assertThrows(BusinessException.class, () -> InputValidator.validateIdNumber("097090000001"));     // province 097 > 096
    }

    @Test
    void validateFullName_rejectsDigitsSpecialCharsAndOver100Chars() {
        assertEquals("Nguyễn Thị Kim Thoa", InputValidator.validateFullName("  Nguyễn   Thị Kim Thoa ", "họ tên"));
        assertThrows(BusinessException.class, () -> InputValidator.validateFullName("Nguyễn Văn 1", "họ tên"));
        assertThrows(BusinessException.class, () -> InputValidator.validateFullName("Nguyễn@An", "họ tên"));
        assertThrows(BusinessException.class, () -> InputValidator.validateFullName("A".repeat(101), "họ tên"));
    }

    @Test
    void validatePhone_acceptsValid10DigitStartingWithZero() {
        assertEquals("0912345678", InputValidator.validatePhone(" 0912345678 "));
        assertEquals("", InputValidator.validatePhone(""));
        assertThrows(BusinessException.class, () -> InputValidator.validatePhone("1912345678"));
        assertThrows(BusinessException.class, () -> InputValidator.validatePhone("09123abcde"));
        assertThrows(BusinessException.class, () -> InputValidator.validatePhone("0912345"));
    }

    @Test
    void pageResult_limitsMax10ItemsPerPageAndClampsOutOfRange() {
        List<Integer> data = IntStream.rangeClosed(1, 23).boxed().toList();

        PageResult<Integer> p1 = PageResult.of(data, 1, 10);
        assertEquals(10, p1.items().size());
        assertEquals(1, p1.page());
        assertEquals(3, p1.totalPages());
        assertFalse(p1.hasPrev());
        assertTrue(p1.hasNext());

        PageResult<Integer> p3 = PageResult.of(data, 99, 10);
        assertEquals(3, p3.page());
        assertEquals(3, p3.items().size());
        assertEquals(List.of(21, 22, 23), p3.items());
        assertTrue(p3.hasPrev());
        assertFalse(p3.hasNext());
    }
}
