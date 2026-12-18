package com.bluemoon.payment.dto;

import java.math.BigDecimal;
import java.util.List;

public record CollectResult(List<String> receiptNos, BigDecimal allocated, BigDecimal unallocated) {}