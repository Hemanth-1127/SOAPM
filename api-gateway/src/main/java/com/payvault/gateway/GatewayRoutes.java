package com.payvault.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.stripPrefix;
import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

@Configuration
public class GatewayRoutes {

    // USER SERVICE
    @Bean
    public RouterFunction<ServerResponse> userServiceRoute() {
        return route("user-service")
                .route(path("/api/users/**"), http())
                .before(stripPrefix(1))
                .filter(lb("user-service"))
                .build();
    }

    // WALLET SERVICE
    @Bean
    public RouterFunction<ServerResponse> walletServiceRoute() {
        return route("wallet-service")
                .route(path("/api/wallets/**"), http())
                .before(stripPrefix(1))
                .filter(lb("wallet-service"))
                .build();
    }

    // AUTH SERVICE
    @Bean
    public RouterFunction<ServerResponse> authServiceRoute() {
        return route("auth-service")
                .route(path("/api/auth/**"), http())
                .before(stripPrefix(1))
                .filter(lb("auth-service"))
                .build();
    }

    // TRANSACTION SERVICE
    @Bean
    public RouterFunction<ServerResponse> transactionServiceRoute() {
        return route("transaction-service")
                .route(path("/api/transactions/**"), http())
                .before(stripPrefix(1))
                .filter(lb("transaction-service"))
                .build();
    }
}