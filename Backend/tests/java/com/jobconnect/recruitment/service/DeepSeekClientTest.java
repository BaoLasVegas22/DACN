package com.jobconnect.recruitment.service;

import com.jobconnect.common.ApiException;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.math.BigDecimal;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;

class DeepSeekClientTest {
 HttpServer server;DeepSeekClient client;AtomicInteger calls;AtomicReference<String> reply,body;AtomicInteger status,delay;
 @BeforeEach void setup()throws Exception{
  calls=new AtomicInteger();reply=new AtomicReference<>("{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"{\\\"answer\\\":\\\"Xin chào\\\"}\"}}],\"usage\":{\"prompt_tokens\":20,\"completion_tokens\":10}}");body=new AtomicReference<>();status=new AtomicInteger(200);delay=new AtomicInteger();
  server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.createContext("/chat/completions",exchange->{calls.incrementAndGet();body.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));assertThat(exchange.getRequestHeaders().getFirst("Authorization")).isEqualTo("Bearer test-key");if(delay.get()>0)try{Thread.sleep(delay.get());}catch(InterruptedException e){Thread.currentThread().interrupt();}byte[] bytes=reply.get().getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(status.get(),bytes.length);try(var stream=exchange.getResponseBody()){stream.write(bytes);}});server.start();
  client=new DeepSeekClient(new AiProperties(true,"test-key","deepseek-flash",new BigDecimal("1"),10),new ObjectMapper(),URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/chat/completions"),Duration.ofSeconds(2));
 }
 @AfterEach void stop(){server.stop(0);}
 @Test void sendsServerAuthenticatedJsonModeWithoutToolsOrThinkingAndReadsUsage(){
  var result=client.complete("Return JSON only.","{\"skills\":[\"Marketing\"]}",500);
  assertThat(result.content()).contains("Xin chào");assertThat(result.promptTokens()).isEqualTo(20);assertThat(result.completionTokens()).isEqualTo(10);
  var request=new ObjectMapper().readTree(body.get());assertThat(request.get("response_format").get("type").stringValue()).isEqualTo("json_object");assertThat(request.get("thinking").get("type").stringValue()).isEqualTo("disabled");assertThat(request.has("tools")).isFalse();assertThat(request.get("max_tokens").asInt()).isEqualTo(500);
 }
 @Test void rejectsBlankTruncatedAndInvalidProviderResponsesWithoutFakeResults(){
  for(String invalid:new String[]{"{}","{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"{}\"}}]}","{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"   \"}}]}","not json"}){reply.set(invalid);assertThatThrownBy(()->client.complete("JSON","{}",500)).isInstanceOf(ApiException.class);}
 }
 @Test void providerFailureDoesNotRetryOrExposeProviderBody(){status.set(429);reply.set("private-provider-error test-key");assertThatThrownBy(()->client.complete("JSON","{}",500)).isInstanceOf(ApiException.class).hasMessageNotContaining("test-key").hasMessageNotContaining("private-provider-error");assertThat(calls.get()).isEqualTo(1);}
 @Test void providerTimeoutIsReportedWithoutReturningFakeContent(){
  delay.set(300);var timeoutClient=new DeepSeekClient(new AiProperties(true,"test-key","deepseek-flash",BigDecimal.ONE,10),new ObjectMapper(),URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/chat/completions"),Duration.ofMillis(80));
  assertThatThrownBy(()->timeoutClient.complete("JSON","{}",500)).isInstanceOfSatisfying(ApiException.class,error->assertThat(error.getCode()).isEqualTo("AI_TIMEOUT"));
 }
 @Test void credentialsAreRedacted(){assertThat(new AiProperties(true,"private-key","deepseek-flash",BigDecimal.ONE,10).toString()).doesNotContain("private-key");}
}
