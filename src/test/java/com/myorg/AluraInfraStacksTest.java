package com.myorg;

import org.junit.jupiter.api.Test;
import software.amazon.awscdk.App;
import software.amazon.awscdk.assertions.Template;

import java.util.Map;

class AluraInfraStacksTest {

    @Test
    void clusterDeveSerCriadoNaVpcInformada() {
        App app = new App();
        AluraVpcStack vpcStack = new AluraVpcStack(app, "Vpc");
        AluraClusterStack clusterStack = new AluraClusterStack(app, "Cluster", vpcStack.getVpc());

        Template template = Template.fromStack(clusterStack);

        template.hasResourceProperties("AWS::ECS::Cluster", Map.of("ClusterName", "cluster-alura-food"));
    }

    @Test
    void bancoDeveUsarSenhaGeradaNoSecretsManager() {
        App app = new App();
        AluraVpcStack vpcStack = new AluraVpcStack(app, "Vpc");
        AluraRdsStack rdsStack = new AluraRdsStack(app, "Rds", vpcStack.getVpc());

        Template template = Template.fromStack(rdsStack);

        template.resourceCountIs("AWS::SecretsManager::Secret", 1);
        template.hasResourceProperties("AWS::RDS::DBInstance", Map.of("Engine", "mysql"));
    }
}
