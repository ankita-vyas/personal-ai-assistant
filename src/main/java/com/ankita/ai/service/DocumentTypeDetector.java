package com.ankita.ai.service;

import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class DocumentTypeDetector {

    public String detect(String documentText) {

        String text = documentText.toUpperCase(Locale.ROOT);

        // Form 16 must be checked before payslip.
        if (text.contains("FORM NO. 16")
                || text.contains("FORM 16")
                || text.contains("CERTIFICATE UNDER SECTION 203")) {
            return "TAX_DOCUMENT";
        }

        if (text.contains("PAYSLIP")
                || text.contains("SALARY SLIP")) {
            return "PAYSLIP";
        }

        if (text.contains("COST SHEET")
                && (text.contains("CARPET AREA")
                || text.contains("BASE RATE"))) {
            return "PROPERTY_COST_SHEET";
        }

        return null;
    }
}
