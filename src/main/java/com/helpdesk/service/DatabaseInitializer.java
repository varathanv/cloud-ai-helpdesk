package com.helpdesk.service;

import com.helpdesk.model.KnowledgeBase;
import com.helpdesk.model.User;
import com.helpdesk.repository.KnowledgeBaseRepository;
import com.helpdesk.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.Arrays;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private KnowledgeBaseRepository knowledgeBaseRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // 1. Seed Users if table is empty
        if (userRepository.count() == 0) {
            User admin = User.builder()
                    .username("admin")
                    .email("admin@helpdesk.com")
                    .password(passwordEncoder.encode("adminpassword"))
                    .role("ADMIN")
                    .build();

            User employee = User.builder()
                    .username("employee")
                    .email("employee@helpdesk.com")
                    .password(passwordEncoder.encode("employeepassword"))
                    .role("EMPLOYEE")
                    .build();

            userRepository.saveAll(Arrays.asList(admin, employee));
        }

        // 2. Seed Knowledge Base if empty
        if (knowledgeBaseRepository.count() == 0) {
            KnowledgeBase wifi = KnowledgeBase.builder()
                    .problemKeyword("wifi")
                    .solution("Connect to the office SSID network and authenticate using your Active Directory login credentials. If authentication fails, reset your AD password.")
                    .category("Network Problem")
                    .build();

            KnowledgeBase password = KnowledgeBase.builder()
                    .problemKeyword("password")
                    .solution("Reset your domain password using the IT Self-Service Portal at http://identity.helpdesk.internal or contact Security Team.")
                    .category("Account Access")
                    .build();

            KnowledgeBase vpn = KnowledgeBase.builder()
                    .problemKeyword("vpn")
                    .solution("Disconnect VPN, restart your GlobalProtect or Cisco AnyConnect client, verify your local internet router, and authenticate with MFA.")
                    .category("Network Problem")
                    .build();

            KnowledgeBase printer = KnowledgeBase.builder()
                    .problemKeyword("printer")
                    .solution("Check power and network cables. If print spooler is stuck, open Services.msc, stop 'Print Spooler', clear files in C:\\Windows\\System32\\spool\\PRINTERS, then restart 'Print Spooler'.")
                    .category("Printer Issue")
                    .build();

            KnowledgeBase excel = KnowledgeBase.builder()
                    .problemKeyword("excel")
                    .solution("Try launching Excel in Safe Mode by holding Ctrl key while starting it. If the error continues, repair MS Office installation from Control Panel.")
                    .category("Software Issue")
                    .build();

            KnowledgeBase outlook = KnowledgeBase.builder()
                    .problemKeyword("outlook")
                    .solution("Go to Control Panel > Mail > Show Profiles, and add a new profile. If it freezes, try running 'outlook.exe /safe' or check if your mail server cache is full.")
                    .category("Software Issue")
                    .build();

            knowledgeBaseRepository.saveAll(Arrays.asList(wifi, password, vpn, printer, excel, outlook));
        }
    }
}
