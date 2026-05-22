package com.myorg;

import software.amazon.awscdk.Fn;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ecs.Cluster;
import software.amazon.awscdk.services.ecs.ContainerImage;
import software.amazon.awscdk.services.ecs.DeploymentCircuitBreaker;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedFargateService;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedTaskImageOptions;
import software.constructs.Construct;

import java.util.HashMap;
import java.util.Map;

public class AluraServiceStack extends Stack {
    public AluraServiceStack(final Construct scope, final String id, final Cluster cluster) {
        this(scope, id, null, cluster);
    }

    public AluraServiceStack(final Construct scope, final String id, final StackProps props, final Cluster cluster) {
        super(scope, id, props);

        Map<String, String> autenticacao= new HashMap<>();
        autenticacao.put("SPRING_DATASOURCE_URL", "jdbc:mysql://" + Fn.importValue( "pedidos-db-endpoint") + ":3306/alurafood-pedidos?createDatabaseIfNotExist=true");
        autenticacao.put("SPRING_DATASOURCE_USERNAME", "admin");
        autenticacao.put("SPRING_DATASOURCE_PASSWORD", Fn.importValue("pedidos-db-senha"));


        // Instancia o padrão armazenando o resultado em uma variável
        ApplicationLoadBalancedFargateService aluraService = ApplicationLoadBalancedFargateService.Builder.create(this, "AluraService")
                .serviceName("alura-service-pedido")
                .cluster(cluster)           // Required
                .cpu(512)                   // Default is 256
                .desiredCount(1)            // Default is 1
                .listenerPort(8080)
                .assignPublicIp(true)
                .taskImageOptions(
                        ApplicationLoadBalancedTaskImageOptions.builder()
                                .image(ContainerImage.fromRegistry("leonardogarconi/pedidos-ms"))
                                .containerPort(8080)
                                .containerName("pedidos-ms")
                                .environment(autenticacao)
                                .build())
                .memoryLimitMiB(1024)       // Default is 512
                .publicLoadBalancer(true)   // Default is false

                // Corrige o aviso do Circuit Breaker com sucesso
                .circuitBreaker(DeploymentCircuitBreaker.builder().rollback(true).build())
                .build();

        // Corrige o aviso do minHealthyPercent aplicando a configuração diretamente no CfnService subjacente
        if (aluraService.getService().getNode().getDefaultChild() instanceof software.amazon.awscdk.services.ecs.CfnService) {
            software.amazon.awscdk.services.ecs.CfnService cfnService =
                    (software.amazon.awscdk.services.ecs.CfnService) aluraService.getService().getNode().getDefaultChild();

            cfnService.setDeploymentConfiguration(
                    software.amazon.awscdk.services.ecs.CfnService.DeploymentConfigurationProperty.builder()
                            .minimumHealthyPercent(100)
                            .maximumPercent(200)
                            .deploymentCircuitBreaker(
                                    software.amazon.awscdk.services.ecs.CfnService.DeploymentCircuitBreakerProperty.builder()
                                            .enable(true)
                                            .rollback(true)
                                            .build()
                            )
                            .build()
            );
        }
    }
}
