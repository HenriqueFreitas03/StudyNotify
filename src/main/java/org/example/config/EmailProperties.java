package org.example.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "email")
public class EmailProperties {

    private Map<String, Smtp> providers = new HashMap<>();

    public Map<String, Smtp> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, Smtp> providers) {
        this.providers = providers;
    }

    public static class Smtp {
        private String host;
        private int port = 587;
        private String username;
        private String password;

        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}