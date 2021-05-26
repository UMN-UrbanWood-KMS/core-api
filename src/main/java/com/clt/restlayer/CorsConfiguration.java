package com.clt.restlayer;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
//import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurerAdapter;

@Configuration
//@EnableWebMvc
public class CorsConfiguration extends WebMvcConfigurerAdapter
{
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/restlayer/**")
                .allowedMethods("GET", "POST", "PUT", "DELETE");
                //.allowedOrigins("http://localhost:3000","https://dashboard.prabhjotrai.com",
                //        "http://ec2-54-203-145-239.us-west-2.compute.amazonaws.com:3000");
    }
}