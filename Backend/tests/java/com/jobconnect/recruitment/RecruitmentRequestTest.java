package com.jobconnect.recruitment;

import com.jobconnect.recruitment.dto.RecruitmentRequests.*;
import jakarta.validation.Validation;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class RecruitmentRequestTest {
 @Test void interviewDatesMustFitTheDatabaseDateRange(){
  try(var factory=Validation.buildDefaultValidatorFactory()){
   var validator=factory.getValidator();
   assertThat(validator.validate(new Interview(Instant.parse("+10000-01-01T00:00:00Z"),"Văn phòng",""))).isNotEmpty();
   assertThat(validator.validate(new Interview(Instant.now().plusSeconds(86400),"Văn phòng",""))).isEmpty();
  }
 }
 @Test void missingAiConsentIsFalseForOlderApplicationClients(){assertThat(new Apply(1,null,"Ứng viên","0901234567","",null).aiConsent()).isFalse();}
}
