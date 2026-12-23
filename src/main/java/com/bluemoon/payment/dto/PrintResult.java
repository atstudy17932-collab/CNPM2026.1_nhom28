package com.bluemoon.payment.dto;

import com.bluemoon.payment.Receipt;

/** copy = true nghĩa là đây là lần in lại, biên lai phải có chữ BẢN SAO (BR-11). */
public record PrintResult(Receipt receipt, boolean copy) {}