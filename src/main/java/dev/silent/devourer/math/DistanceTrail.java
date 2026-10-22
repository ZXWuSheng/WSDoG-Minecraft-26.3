package dev.silent.devourer.math;

import java.util.ArrayDeque;
import java.util.Deque;

/** A bounded arc-length history, independent of game ticks and entity classes. */
public final class DistanceTrail {
    public record Point(double x, double y, double z) {
        public double distance(Point other) {
            return Math.sqrt(Math.pow(x - other.x, 2) + Math.pow(y - other.y, 2) + Math.pow(z - other.z, 2));
        }
        public Point lerp(Point other, double fraction) {
            return new Point(x + (other.x - x) * fraction, y + (other.y - y) * fraction, z + (other.z - z) * fraction);
        }
    }
    private final Deque<Point> points = new ArrayDeque<>();
    private final double maxLength;
    private double length;

    public DistanceTrail(double maxLength) {
        if (!(maxLength > 0) || !Double.isFinite(maxLength)) throw new IllegalArgumentException("Invalid trail length");
        this.maxLength = maxLength;
    }

    public void add(Point point) {
        if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) {
            throw new IllegalArgumentException("Non-finite position");
        }
        if (!points.isEmpty()) {
            double distance = point.distance(points.getFirst());
            if (distance < 0.01) return;
            length += distance;
        }
        points.addFirst(point);
        while (points.size() > 2) {
            Point oldest = points.removeLast();
            double edge = oldest.distance(points.getLast());
            if (length - edge < maxLength && points.size() < 4096) {
                points.addLast(oldest);
                break;
            }
            length -= edge;
        }
    }

    public Point sample(double distance) {
        if (points.isEmpty()) throw new IllegalStateException("Empty trail");
        if (distance <= 0) return points.getFirst();
        Point previous = points.getFirst();
        double remaining = distance;
        for (Point point : points) {
            double edge = previous.distance(point);
            if (edge > 0 && remaining <= edge) return previous.lerp(point, remaining / edge);
            remaining -= edge;
            previous = point;
        }
        return points.getLast();
    }

    public boolean isEmpty() { return points.isEmpty(); }
    public int size() { return points.size(); }
    public void clear() { points.clear(); length = 0; }
}
