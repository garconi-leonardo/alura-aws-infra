package com.myorg;

import org.jetbrains.annotations.Nullable;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;
import software.amazon.awscdk.services.ec2.Vpc;
import software.amazon.awscdk.services.ecs.Cluster;
import software.constructs.Construct;

public class AluraClusterStack extends Stack {

    private  Cluster cluster;

    public AluraClusterStack(final Construct scope, final String id, final Vpc vpc) {
        this(scope, id, null, vpc);
    }

    public AluraClusterStack(@Nullable Construct scope, @Nullable String id, @Nullable StackProps props,  final Vpc vpc) {
        super(scope, id, props);

        Cluster cluster = Cluster.Builder.create(this, "AluraCluster")
                .clusterName("cluster-alura-food")
                .vpc(vpc)
                .build();

    }

    public Cluster getCluster() {
        return cluster;
    }

}
