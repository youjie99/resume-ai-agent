package com.resumeai.server.config;


import com.resumeai.server.utils.JwtUtil;
import com.resumeai.server.utils.UserContext;


import jakarta.servlet.*;
import jakarta.servlet.http.*;


import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;


import java.io.IOException;



@Component
public class JwtFilter
        extends OncePerRequestFilter {



    private final JwtUtil jwtUtil;



    public JwtFilter(
            JwtUtil jwtUtil
    ){

        this.jwtUtil = jwtUtil;

    }





    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    )
            throws ServletException, IOException {



        //跨域预检直接放行
        if(request.getMethod()
                .equalsIgnoreCase("OPTIONS")){


            chain.doFilter(
                    request,
                    response
            );


            return;

        }



        try {


            String header =
                    request.getHeader(
                            "Authorization"
                    );



            if(header != null
                    && header.startsWith("Bearer ")) {



                String token =
                        header.substring(7);



                Long userId =
                        jwtUtil.getUserId(token);



                if(userId != null){


                    UserContext.setUserId(
                            userId
                    );
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(
                                    userId.toString(), null,
                                    AuthorityUtils.createAuthorityList("ROLE_USER")));


                }


            }



            chain.doFilter(
                    request,
                    response
            );



        }
        catch(Exception e){


            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );


            response.setContentType(
                    "application/json;charset=UTF-8"
            );


            response.getWriter()
                    .write(
                            """
                            {
                              "message":"token无效或已过期"
                            }
                            """
                    );


        }
        finally {


            //清理线程变量
            UserContext.clear();
            SecurityContextHolder.clearContext();


        }



    }



}
