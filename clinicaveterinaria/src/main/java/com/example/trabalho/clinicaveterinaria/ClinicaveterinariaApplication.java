package com.example.trabalho.clinicaveterinaria;

import org.apache.catalina.Context;
import org.apache.catalina.connector.Connector;
import org.apache.tomcat.util.descriptor.web.SecurityCollection;
import org.apache.tomcat.util.descriptor.web.SecurityConstraint;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.servlet.ServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@SpringBootApplication
public class ClinicaveterinariaApplication {

    public static void main(String[] args) {
        SpringApplication.run(
            ClinicaveterinariaApplication.class, args
        );
    }

    @Bean
    @Profile("dev")
    public ServletWebServerFactory servletContainer() {

        TomcatServletWebServerFactory tomcat =
            new TomcatServletWebServerFactory() {

                @Override
                protected void postProcessContext(Context context) {

                    SecurityConstraint securityConstraint =
                        new SecurityConstraint();

                    securityConstraint.setUserConstraint("CONFIDENTIAL");

                    SecurityCollection collection =
                        new SecurityCollection();

                    collection.addPattern("/*");

                    securityConstraint.addCollection(collection);

                    context.addConstraint(securityConstraint);
                }
            };

        tomcat.addAdditionalConnectors(redirectConnector());

        return tomcat;
    }

    private Connector redirectConnector() {

        Connector connector = new Connector(
            TomcatServletWebServerFactory.DEFAULT_PROTOCOL
        );

        connector.setScheme("http");
        connector.setPort(8080);
        connector.setSecure(false);
        connector.setRedirectPort(8443);

        return connector;
    }
}