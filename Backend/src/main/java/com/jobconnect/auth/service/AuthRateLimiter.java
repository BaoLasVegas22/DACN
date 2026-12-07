package com.jobconnect.auth.service;
import com.jobconnect.common.ApiException;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
// shortcut: IP limits group clients behind the Next proxy, configure trusted forwarding before public rollout.
@Service
public class AuthRateLimiter {
 private final StringRedisTemplate redis;private final VerificationTokenService tokens;
 public AuthRateLimiter(StringRedisTemplate redis,VerificationTokenService tokens){this.redis=redis;this.tokens=tokens;}
 public void limit(String scope,int max,Duration ttl){String key="jobconnect:auth:limit:"+tokens.hash(scope);Long count=redis.execute(new org.springframework.data.redis.core.script.DefaultRedisScript<Long>("local n=redis.call('INCR',KEYS[1]); if n==1 then redis.call('PEXPIRE',KEYS[1],ARGV[1]); end; return n",Long.class),java.util.List.of(key),String.valueOf(ttl.toMillis()));if(count!=null&&count>max)throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"RATE_LIMITED","Bạn đã thử quá nhiều lần. Vui lòng thử lại sau.");}
}
