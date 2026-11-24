package com.scu.xmltv;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class XSLTExtensionsTest {

	@Test
	void testFormatDate() {
		String xmltvdt;
		
		xmltvdt = "20270610210000 +0100";
		System.out.println("XMLTV:" + xmltvdt + " ZDT: " + XSLTExtensions.formatDate(xmltvdt, "EEE, dd MMM HH:mm"));
	}

	
	@Test
	void testaddToDate()
	{
		String xmltvdt;
		String newdate;
		xmltvdt = "20261124200000 +0100";
		
		newdate = XSLTExtensions.addToDate(xmltvdt, "MINUTE", -10);
		
		System.out.println("XMLTV: " + xmltvdt + " Adjusted: " + newdate);
		System.out.println("yyyy: " + XSLTExtensions.formatDate(newdate, "yyyy"));
		System.out.println("M   : " + XSLTExtensions.formatDate(newdate, "M"));
		System.out.println("dd  : " + XSLTExtensions.formatDate(newdate, "dd"));
		System.out.println("HH  : " + XSLTExtensions.formatDate(newdate, "HH"));
		System.out.println("mm  : " + XSLTExtensions.formatDate(newdate, "mm"));
	}
}
