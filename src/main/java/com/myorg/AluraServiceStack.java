package com.myorg;

import software.amazon.awscdk.*;
import software.amazon.awscdk.services.applicationautoscaling.EnableScalingProps;
import software.amazon.awscdk.services.ecs.*;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedFargateService;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedTaskImageOptions;
import software.amazon.awscdk.services.logs.LogGroup;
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
                                //agrupa o log no AWS
                                .logDriver(LogDriver.awsLogs(AwsLogDriverProps.builder()
                                .logGroup(LogGroup.Builder.create(this, "PedidosMsLogGroup")
                                        .logGroupName("PedidosMsLog")
                                        .removalPolicy(RemovalPolicy.DESTROY)
                                        .build())
                                .streamPrefix("PedidosMS")
                                .build()))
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

        //configura o redimensionamento automático (Auto Scaling) para um serviço de containers rodando no AWS ECS Fargate usando o AWS

        ScalableTaskCount scalableTarget = aluraService.getService().autoScaleTaskCount(EnableScalingProps.builder()
                .minCapacity(1)
                .maxCapacity(3)
                .build());
        scalableTarget.scaleOnCpuUtilization("CpuScaling", CpuUtilizationScalingProps.builder()
                .targetUtilizationPercent(70)
                .scaleInCooldown(Duration.minutes(3))
                .scaleOutCooldown(Duration.minutes(2))
                .build());
        scalableTarget.scaleOnMemoryUtilization("MemoryScaling", MemoryUtilizationScalingProps.builder()
                .targetUtilizationPercent(65)
                .scaleInCooldown(Duration.minutes(3))
                .scaleOutCooldown(Duration.minutes(2))
                .build());
    }
}
