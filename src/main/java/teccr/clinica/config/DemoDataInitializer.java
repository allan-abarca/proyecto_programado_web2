package teccr.clinica.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import teccr.clinica.data.Usuario;
import teccr.clinica.repository.UsuarioRepository;
import teccr.clinica.service.CitaService;
import teccr.clinica.service.UsuarioService;

import java.time.LocalDate;
import java.time.LocalTime;

@Configuration
@Profile("!test")
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataInitializer {

    @Bean
    ApplicationRunner loadDemoData(UsuarioRepository usuarioRepository,
                                   UsuarioService usuarioService,
                                   CitaService citaService) {
        return args -> {
            if (usuarioRepository.count() != 0) {
                return;
            }

            usuarioService.registrar("admin", "admin123", "Recepción Clínica",
                    "admin@clinica.com", Usuario.Tipo.ADMIN);
            Usuario ana = usuarioService.registrar("paciente1", "1234", "Ana Rojas",
                    "ana@correo.com", Usuario.Tipo.PACIENTE);
            Usuario luis = usuarioService.registrar("paciente2", "1234", "Luis Mora",
                    "luis@correo.com", Usuario.Tipo.PACIENTE);

            LocalDate primerDia = citaService.proximoDiaHabil(LocalDate.now().plusDays(1));
            citaService.crear(ana, primerDia, LocalTime.of(9, 0));
            citaService.crear(luis, primerDia, LocalTime.of(10, 0));
            citaService.crear(ana, citaService.proximoDiaHabil(primerDia.plusDays(1)), LocalTime.of(14, 0));
        };
    }
}
