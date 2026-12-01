
package com.afterclass.components;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Random;

public class AmbientEffects extends Canvas {

    private final Random random = new Random();

    private static final int PARTICLE_COUNT = 55;

    private final Particle[] particles = new Particle[PARTICLE_COUNT];

    private final AnimationTimer animation;

    private long previousTime = 0;

    public AmbientEffects() {

        setMouseTransparent(true);

        // Initialize dust particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            particles[i] = new Particle();
        }

        animation = new AnimationTimer() {

            @Override
            public void handle(long now) {

                if (previousTime == 0) {
                    previousTime = now;
                    return;
                }

                double deltaTime = (now - previousTime) / 1_000_000_000.0;
                previousTime = now;

                // Prevent large jumps after window lag
                deltaTime = Math.min(deltaTime, 0.05);

                updateParticles(deltaTime);
                render();
            }
        };

        animation.start();
    }

    private void updateParticles(double deltaTime) {

        double width = getWidth();
        double height = getHeight();

        if (width <= 0 || height <= 0) {
            return;
        }

        for (Particle particle : particles) {

            // Gentle upward and sideways movement
            particle.x += particle.speedX * deltaTime;
            particle.y -= particle.speedY * deltaTime;

            // Gentle floating motion
            particle.phase += deltaTime * particle.waveSpeed;

            particle.x += Math.sin(particle.phase) * 3 * deltaTime;

            // Slowly fade particles in and out
            particle.alpha = 0.25 +
                    (Math.sin(particle.phase * 0.7) + 1) * 0.15;

            // Respawn when particle leaves the screen
            if (particle.y < -10 ||
                particle.x < -10 ||
                particle.x > width + 10) {

                particle.reset(width, height);
            }
        }
    }

    private void render() {

        GraphicsContext gc = getGraphicsContext2D();

        double width = getWidth();
        double height = getHeight();

        gc.clearRect(0, 0, width, height);

        // =====================================
        // SOFT GOLDEN SUNLIGHT
        // =====================================

        gc.setFill(Color.rgb(255, 220, 150, 0.035));

        gc.fillPolygon(
                new double[]{
                    width * 0.60,
                    width * 0.76,
                    width * 0.96,
                    width * 0.84
                },
                new double[]{
                    0,
                    0,
                    height,
                    height
                },
                4
        );

        gc.setFill(Color.rgb(255, 235, 190, 0.025));

        gc.fillPolygon(
                new double[]{
                    width * 0.78,
                    width * 0.88,
                    width,
                    width
                },
                new double[]{
                    0,
                    0,
                    height * 0.85,
                    height
                },
                4
        );

        // =====================================
        // FLOATING DUST PARTICLES
        // =====================================

        for (Particle particle : particles) {

            gc.setGlobalAlpha(particle.alpha);

            // Outer glow
            gc.setFill(Color.rgb(255, 230, 170, 0.18));

            gc.fillOval(
                    particle.x - particle.radius * 2,
                    particle.y - particle.radius * 2,
                    particle.radius * 4,
                    particle.radius * 4
            );

            // Main particle
            gc.setFill(Color.rgb(255, 239, 200));

            gc.fillOval(
                    particle.x - particle.radius / 2,
                    particle.y - particle.radius / 2,
                    particle.radius,
                    particle.radius
            );
        }

        gc.setGlobalAlpha(1.0);
    }

    // =====================================
    // PARTICLE CLASS
    // =====================================

    private class Particle {

        double x;
        double y;

        double radius;

        double speedX;
        double speedY;

        double alpha;
        double phase;
        double waveSpeed;

        Particle() {
            reset(1200, 675);
        }

        void reset(double width, double height) {

            x = random.nextDouble() * width;
            y = random.nextDouble() * height;

            radius = 1.5 + random.nextDouble() * 2.0;

            speedX = -5 + random.nextDouble() * 10;

            speedY = 5 + random.nextDouble() * 12;

            alpha = 0.3;

            phase = random.nextDouble() * Math.PI * 2;

            waveSpeed = 0.5 + random.nextDouble() * 1.2;
        }
    }

    public void stopAnimation() {
        animation.stop();
    }
}
