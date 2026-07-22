package com.trident.lands.performance;

import com.trident.lands.claim.Claim;
import com.trident.lands.claim.ChunkPoint;
import com.trident.lands.util.ChunkKey;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ClaimClusterService {

    public List<Set<ChunkPoint>> connectedClusters(List<Claim> claims, UUID owner) {
        Set<ChunkPoint> points = claims.stream()
                .filter(c -> c.ownerUUID().equals(owner))
                .map(c -> new ChunkPoint(c.chunkX(), c.chunkZ()))
                .collect(Collectors.toSet());
        List<Set<ChunkPoint>> clusters = new ArrayList<>();
        Set<ChunkPoint> visited = new HashSet<>();
        for (ChunkPoint point : points) {
            if (visited.contains(point)) {
                continue;
            }
            Set<ChunkPoint> cluster = new HashSet<>();
            ArrayDeque<ChunkPoint> queue = new ArrayDeque<>();
            queue.add(point);
            visited.add(point);
            while (!queue.isEmpty()) {
                ChunkPoint current = queue.poll();
                cluster.add(current);
                for (ChunkPoint next : neighbors(current)) {
                    if (points.contains(next) && visited.add(next)) {
                        queue.add(next);
                    }
                }
            }
            clusters.add(cluster);
        }
        return clusters;
    }

    public Set<ChunkPoint> borderPoints(Set<ChunkPoint> cluster) {
        Set<ChunkPoint> border = new HashSet<>();
        for (ChunkPoint point : cluster) {
            for (ChunkPoint near : neighbors(point)) {
                if (!cluster.contains(near)) {
                    border.add(point);
                    break;
                }
            }
        }
        return border;
    }

    private List<ChunkPoint> neighbors(ChunkPoint point) {
        return List.of(
                new ChunkPoint(point.x() + 1, point.z()),
                new ChunkPoint(point.x() - 1, point.z()),
                new ChunkPoint(point.x(), point.z() + 1),
                new ChunkPoint(point.x(), point.z() - 1)
        );
    }
}
