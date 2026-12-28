package com.huwng.alterna.worldgen.sea;

/** The crack's own axes: A runs along it, B across it, both measured from its middle at sea-floor depth. */
record SeaFrame(double centerX, double centerZ, double cos, double sin) {
    double a(double x, double z) {
        return (x - this.centerX) * this.cos + (z - this.centerZ) * this.sin;
    }

    double b(double x, double z) {
        return -(x - this.centerX) * this.sin + (z - this.centerZ) * this.cos;
    }

    double x(double a, double b) {
        return this.centerX + a * this.cos - b * this.sin;
    }

    double z(double a, double b) {
        return this.centerZ + a * this.sin + b * this.cos;
    }
}
