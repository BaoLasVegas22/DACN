package com.jobconnect.recruitment.service;

import com.jobconnect.common.ApiException;
import java.io.*;
import java.util.*;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;

final class CvText {
 private CvText(){}
 record Content(String text,String source){@Override public String toString(){return "Content[REDACTED]";}}
 private static ApiException invalid(){return new ApiException(HttpStatus.BAD_REQUEST,"AI_CV_UNREADABLE","CV chưa có nội dung đọc được. Hãy điền nội dung CV trên website hoặc chọn PDF có văn bản, tối đa 20 trang. PDF ảnh quét cần được chuyển thành văn bản trước.");}
 static Content read(Map<String,Object> cv,byte[] pdf){
  var parts=new ArrayList<String>();for(String field:List.of("title","summary","experience","education","skills")){Object value=cv.get(field);if(value instanceof String text&&!text.isBlank()&&!(field.equals("title")&&text.equals("Hồ sơ ứng tuyển")))parts.add(field+": "+text);}
  String structured=String.join("\n",parts),extracted="";
  if(pdf!=null)try(var document=Loader.loadPDF(pdf)){
   if(document.getNumberOfPages()>20||!document.getCurrentAccessPermission().canExtractContent())throw invalid();
   var writer=new BoundedText();new PDFTextStripper().writeText(document,writer);extracted=writer.text.toString().trim();
  }catch(IOException e){if(structured.isBlank())throw invalid();}
  if(structured.isBlank()&&extracted.isBlank())throw invalid();
  String text=(structured+"\n"+extracted).trim();
  for(String field:List.of("name","email","phone")){Object value=cv.get(field);if(value instanceof String known&&known.trim().length()>1)text=Pattern.compile(Pattern.quote(known.trim()),Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(text).replaceAll("[đã ẩn]");}
  text=text.replaceAll("(?i)[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}","[email đã ẩn]").replaceAll("(?<!\\d)(?:\\+?\\d[\\s().-]?){9,15}(?!\\d)","[số liên hệ đã ẩn]");
  return new Content(text,extracted.isBlank()?"structured":structured.isBlank()?"pdf":"pdf+structured");
 }
 private static final class BoundedText extends Writer {
  final StringBuilder text=new StringBuilder();
  @Override public void write(char[] chars,int start,int length)throws IOException{if(text.length()+length>60000)throw new IOException("CV text limit");text.append(chars,start,length);}
  @Override public void flush(){}
  @Override public void close(){}
 }
}
