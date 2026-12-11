package com.teachus.backend;

import com.teachus.backend.config.DevDataInitializer;
import com.teachus.backend.config.JwtProperties;
import com.teachus.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductionConfigReadinessTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void actuatorHealth_isPubliclyReachableAndReturnsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void jwtProperties_rejectsBlankOrWeakSecret() {
        JwtProperties blank = new JwtProperties();
        blank.setSecret("   ");
        assertThatThrownBy(() -> ReflectionTestUtils.invokeMethod(blank, "validate"))
                .isInstanceOf(IllegalStateException.class);

        JwtProperties weak = new JwtProperties();
        weak.setSecret("short-secret");
        assertThatThrownBy(() -> ReflectionTestUtils.invokeMethod(weak, "validate"))
                .isInstanceOf(IllegalStateException.class);

        JwtProperties strong = new JwtProperties();
        strong.setSecret(Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes()));
        ReflectionTestUtils.invokeMethod(strong, "validate");
    }

    @Test
    void devDataInitializer_skipsShortOrEmptyPasswordInProdProfile() {
        UserRepository userRepo = mock(UserRepository.class);
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");

        DevDataInitializer initializer = new DevDataInitializer(
                mock(CollegeRepository.class),
                mock(DepartmentRepository.class),
                mock(CourseRepository.class),
                mock(AcademicYearRepository.class),
                mock(SemesterRepository.class),
                mock(RoleRepository.class),
                userRepo,
                mock(StudentRepository.class),
                mock(ParentRepository.class),
                mock(StudentParentMappingRepository.class),
                mock(PasswordEncoder.class),
                env
        );

        ReflectionTestUtils.setField(initializer, "seedPassword", "short123");
        initializer.run(new DefaultApplicationArguments());
        verifyNoInteractions(userRepo);

        ReflectionTestUtils.setField(initializer, "seedPassword", "");
        initializer.run(new DefaultApplicationArguments());
        verifyNoInteractions(userRepo);
    }
}
