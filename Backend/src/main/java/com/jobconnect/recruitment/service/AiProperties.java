package com.jobconnect.recruitment.service;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated @ConfigurationProperties("app.ai")
public record AiProperties(boolean enabled,String apiKey,
 @NotNull @Pattern(regexp="deepseek-flash|deepseek-v4-pro") String model,
 @NotNull @DecimalMin("0") @DecimalMax("100000") BigDecimal monthlyBudgetUsd,
 @Min(1) @Max(100) int dailyRequestsPerUser) {
 @Override public String toString(){return "AiProperties[REDACTED]";}
 public BigDecimal cost(long input,long output){
  // Peak cache-miss prices reserve an upper estimate; see the linked provider pricing in Backend/README.md.
  var inputRate=new BigDecimal(model.equals("deepseek-v4-pro")?"1.32":"0.30");
  var outputRate=new BigDecimal(model.equals("deepseek-v4-pro")?"3.96":"1.20");
  return inputRate.multiply(BigDecimal.valueOf(input)).add(outputRate.multiply(BigDecimal.valueOf(output))).divide(new BigDecimal("1000000"),8,java.math.RoundingMode.UP);
 }
}
