package com.jobconnect.recruitment.service;

import com.jobconnect.common.ApiException;
import java.util.Map;
import java.io.ByteArrayOutputStream;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class CvTextTest {
 byte[] pdf(String text,int pages)throws Exception{
  try(var document=new PDDocument();var bytes=new ByteArrayOutputStream()){
   for(int i=0;i<pages;i++)document.addPage(new PDPage());
   if(!text.isEmpty())try(var stream=new PDPageContentStream(document,document.getPage(0))){stream.beginText();stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),12);stream.newLineAtOffset(40,700);stream.showText(text);stream.endText();}
   document.save(bytes);return bytes.toByteArray();
  }
 }
 @Test void readsActualPdfAndRedactsKnownContacts()throws Exception{
  var result=CvText.read(Map.of("name","Private Name","email","private@example.test","phone","0901234567"),pdf("Private Name private@example.test 0901234567 Java Spring Boot",1));
  assertThat(result.text()).contains("Java Spring Boot").doesNotContain("Private Name","private@example.test","0901234567");assertThat(result.source()).isEqualTo("pdf");
 }
 @Test void requiresReadableContentAndBoundsPageCount()throws Exception{
  byte[] scanned=pdf("",1),large=pdf("Java",21);
  assertThatThrownBy(()->CvText.read(Map.of(),scanned)).isInstanceOf(ApiException.class);
  assertThatThrownBy(()->CvText.read(Map.of(),large)).isInstanceOf(ApiException.class);
  assertThatThrownBy(()->CvText.read(Map.of(),"%PDF-invalid".getBytes())).isInstanceOf(ApiException.class);
 }
 @Test void completedStructuredFieldsRemainUsableWhenPdfHasNoText()throws Exception{
  assertThat(CvText.read(Map.of("skills","Java, Spring Boot"),pdf("",1)).text()).contains("Java, Spring Boot");
 }
}
