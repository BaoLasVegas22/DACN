package com.jobconnect.auth.config;
import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.repository.UserAccountRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component
public class SessionValidityFilter extends OncePerRequestFilter {
 private final UserAccountRepository users;
 public SessionValidityFilter(UserAccountRepository users){this.users=users;}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth!=null&&auth.isAuthenticated()&&!(auth instanceof AnonymousAuthenticationToken)){
   var user=users.findByEmail(auth.getName());var session=request.getSession(false);
   int version=session!=null&&session.getAttribute("credentialVersion") instanceof Integer number?number:0;
   // A legacy session may only authenticate an account created before that session.
   boolean differentAccount = session!=null && user.isPresent() && (session.getAttribute("accountId") instanceof String id
       ? !user.get().getId().equals(id)
       : user.get().getCreatedAt().toEpochMilli()>=session.getCreationTime());
   if(differentAccount||user.isEmpty()||user.get().getStatus()!=AccountStatus.ACTIVE||user.get().getCredentialVersion()!=version){
    if(session!=null)session.invalidate();SecurityContextHolder.clearContext();response.setStatus(401);response.setContentType("application/json;charset=UTF-8");response.getWriter().write("{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"Phiên đăng nhập đã hết hiệu lực. Vui lòng đăng nhập lại.\",\"fieldErrors\":{}}");return;
   }
  }
  chain.doFilter(request,response);
 }
}
