package com.myorg;

import software.amazon.awscdk.Duration;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.applicationautoscaling.EnableScalingProps;
import software.amazon.awscdk.services.ecs.AwsLogDriverProps;
import software.amazon.awscdk.services.ecs.Cluster;
import software.amazon.awscdk.services.ecs.ContainerImage;
import software.amazon.awscdk.services.ecs.CpuUtilizationScalingProps;
import software.amazon.awscdk.services.ecs.DeploymentCircuitBreaker;
import software.amazon.awscdk.services.ecs.LogDriver;
import software.amazon.awscdk.services.ecs.MemoryUtilizationScalingProps;
import software.amazon.awscdk.services.ecs.ScalableTaskCount;
import software.amazon.awscdk.services.ecs.Secret;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedFargateService;
import software.amazon.awscdk.services.ecs.patterns.ApplicationLoadBalancedTaskImageOptions;
import software.amazon.awscdk.services.logs.LogGroup;
import software.amazon.awscdk.services.rds.DatabaseInstance;
import software.constructs.Construct;

import java.util.Map;

public class AluraServiceStack extends Stack {

    private static final String IMAGEM = "leonardogarconi/pedidos-ms";

    public AluraServiceStack(final Construct scope, final String id, final Cluster cluster,
                             final DatabaseInstance database) {
        this(scope, id, null, cluster, database);
    }

    public AluraServiceStack(final Construct scope, final String id, final StackProps props,
                             final Cluster cluster, final DatabaseInstance database) {
        super(scope, id, props);

        Map<String, String> ambiente = Map.of(
                "SPRING_DATASOURCE_URL", "jdbc:mysql://" + database.getDbInstanceEndpointAddress()
                        + ":3306/alurafood-pedidos?createDatabaseIfNotExist=true"
        );

        Map<String, Secret> segredos = Map.of(
                "SPRING_DATASOURCE_USERNAME", Secret.fromSecretsManager(database.getSecret(), "username"),
                "SPRING_DATASOURCE_PASSWORD", Secret.fromSecretsManager(database.getSecret(), "password")
        );

        LogGroup logGroup = LogGroup.Builder.create(this, "PedidosMsLogGroup")
                .logGroupName("PedidosMsLog")
                .removalPolicy(RemovalPolicy.DESTROY)
                .build();

        ApplicationLoadBalancedFargateService service = ApplicationLoadBalancedFargateService.Builder
                .create(this, "AluraService")
                .serviceName("alura-service-pedido")
                .cluster(cluster)
                .cpu(512)
                .memoryLimitMiB(1024)
                .desiredCount(1)
                .listenerPort(8080)
                .assignPublicIp(true)
                .publicLoadBalancer(true)
                .minHealthyPercent(100)
                .maxHealthyPercent(200)
                .circuitBreaker(DeploymentCircuitBreaker.builder().rollback(true).build())
                .taskImageOptions(ApplicationLoadBalancedTaskImageOptions.builder()
                        .image(ContainerImage.fromRegistry(IMAGEM))
                        .containerName("pedidos-ms")
                        .containerPort(8080)
                        .environment(ambiente)
                        .secrets(segredos)
                        .logDriver(LogDriver.awsLogs(AwsLogDriverProps.builder()
                                .logGroup(logGroup)
                                .streamPrefix("PedidosMS")
                                .build()))
                        .build())
                .build();

        ScalableTaskCount escala = service.getService().autoScaleTaskCount(EnableScalingProps.builder()
                .minCapacity(1)
                .maxCapacity(3)
                .build());

        escala.scaleOnCpuUtilization("CpuScaling", CpuUtilizationScalingProps.builder()
                .targetUtilizationPercent(70)
                .scaleInCooldown(Duration.minutes(3))
                .scaleOutCooldown(Duration.minutes(2))
                .build());

        escala.scaleOnMemoryUtilization("MemoryScaling", MemoryUtilizationScalingProps.builder()
                .targetUtilizationPercent(65)
                .scaleInCooldown(Duration.minutes(3))
                .scaleOutCooldown(Duration.minutes(2))
                .build());
    }
}
