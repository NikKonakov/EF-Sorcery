// Which pixels of the picture belong to the two fighters. The shader has declared Sampler1, how far away everything is.

// From a place in the picture and its distance to a place in the world, seen from the camera.
uniform mat4 ToWorld;
// The boxes of the two fighters, seen from the camera: what stands in them is a figure, all else is the world.
uniform vec3 OneLow;
uniform vec3 OneHigh;
uniform vec3 OtherLow;
uniform vec3 OtherHigh;

bool isIn(vec3 place, vec3 low, vec3 high) {
    return all(greaterThan(place, low)) && all(lessThan(place, high));
}

// 0 = the world, 1 = the one who is struck, 2 = the one who strikes.
int figureAt(vec2 at) {
    float far = texture(Sampler1, at).r;
    if (far >= 1.0) {
        return 0;
    }
    vec4 place = ToWorld * vec4(vec3(at, far) * 2.0 - 1.0, 1.0);
    vec3 here = place.xyz / place.w;
    bool one = isIn(here, OneLow, OneHigh);
    bool other = isIn(here, OtherLow, OtherHigh);
    if (one && other) {
        // The boxes reach into each other: he belongs to the nearer middle.
        vec2 toOne = here.xz - 0.5 * (OneLow.xz + OneHigh.xz);
        vec2 toOther = here.xz - 0.5 * (OtherLow.xz + OtherHigh.xz);
        return dot(toOther, toOther) < dot(toOne, toOne) ? 2 : 1;
    }
    return other ? 2 : one ? 1 : 0;
}

bool isFigure(vec2 at) {
    return figureAt(at) > 0;
}
