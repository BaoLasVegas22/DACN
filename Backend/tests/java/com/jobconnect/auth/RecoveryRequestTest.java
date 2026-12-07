package com.jobconnect.auth;

import com.jobconnect.auth.controller.RecoveryController;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RecoveryRequestTest {
 @Test void resetRequestDoesNotExposeCredentialsInLogs(){
  var request=new RecoveryController.Reset("test-reset-token","test-secret-password");
  assertThat(request.toString()).doesNotContain("test-reset-token","test-secret-password");
  assertThat(new RecoveryController.ChangePassword("current-secret","new-secret").toString()).doesNotContain("current-secret","new-secret");
 }
}
