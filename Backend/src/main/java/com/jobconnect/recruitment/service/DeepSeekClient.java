package com.jobconnect.recruitment.service;

import com.jobconnect.common.ApiException;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component @EnableConfigurationProperties(AiProperties.class)
public class DeepSeekClient {
 private final AiProperties properties;private final ObjectMapper json;private final URI endpoint;private final Duration timeout;
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
 @Autowired public DeepSeekClient(AiProperties properties,ObjectMapper json){this(properties,json,URI.create("https://api.deepseek.com/chat/completions"),Duration.ofSeconds(35));}
 DeepSeekClient(AiProperties properties,ObjectMapper json,URI endpoint,Duration timeout){this.properties=properties;this.json=json;this.endpoint=endpoint;this.timeout=timeout;}
 public record Completion(String content,int promptTokens,int completionTokens){@Override public String toString(){return "Completion[REDACTED]";}}
 private ApiException invalid(){return new ApiException(HttpStatus.BAD_GATEWAY,"AI_INVALID_RESPONSE","AI chưa trả về kết quả đầy đủ. Hãy thử lại với ít hồ sơ hơn.");}
 public int inputBound(String system,String payload){return body(system,payload,4096).getBytes(StandardCharsets.UTF_8).length+2048;}
 private String body(String system,String payload,int limit){return json.writeValueAsString(Map.of("model",properties.model(),"thinking",Map.of("type","disabled"),"response_format",Map.of("type","json_object"),"max_tokens",limit,"stream",false,"messages",List.of(Map.of("role","system","content",system),Map.of("role","user","content",payload))));}
 public Completion complete(String system,String payload,int outputLimit){
  if(outputLimit<1||outputLimit>4096||inputBound(system,payload)>200000)throw new ApiException(HttpStatus.BAD_REQUEST,"AI_INPUT_TOO_LARGE","Nội dung quá dài. Hãy chọn ít hồ sơ hơn hoặc rút gọn phần mô tả.");
  var request=HttpRequest.newBuilder(endpoint).timeout(timeout).header("Content-Type","application/json").header("Authorization","Bearer "+properties.apiKey()).POST(HttpRequest.BodyPublishers.ofString(body(system,payload,outputLimit),StandardCharsets.UTF_8)).build();
  try{
   var response=http.send(request,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
   if(response.statusCode()!=200)throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_PROVIDER_UNAVAILABLE","Dịch vụ AI đang bận hoặc chưa thể kết nối. Vui lòng thử lại sau.");
   if(response.body().length()>100000)throw invalid();
   var root=json.readTree(response.body());var choice=root.path("choices").path(0);var content=choice.path("message").path("content");
   var input=root.path("usage").path("prompt_tokens");var output=root.path("usage").path("completion_tokens");
   if(!choice.path("finish_reason").stringValue().equals("stop")||!content.isString()||content.stringValue().isBlank()||!input.isIntegralNumber()||!output.isIntegralNumber())throw invalid();
   if(!input.canConvertToInt()||!output.canConvertToInt()||input.asLong()<0||input.asLong()>inputBound(system,payload)||output.asLong()<0||output.asLong()>outputLimit)throw invalid();
   return new Completion(content.stringValue(),input.asInt(),output.asInt());
  }catch(java.net.http.HttpTimeoutException e){throw new ApiException(HttpStatus.GATEWAY_TIMEOUT,"AI_TIMEOUT","AI phản hồi quá chậm. Chưa có kết quả; bạn có thể thử lại sau.");}
  catch(InterruptedException e){Thread.currentThread().interrupt();throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_INTERRUPTED","Yêu cầu AI đã bị gián đoạn.");}
  catch(java.io.IOException e){throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_CONNECTION_FAILED","Chưa kết nối được AI. Vui lòng thử lại sau.");}
  catch(tools.jackson.core.JacksonException e){throw invalid();}
 }
}
