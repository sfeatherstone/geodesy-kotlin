package io.github.sfeatherstone.geodesy.reference

class Vector3dReferenceTest : ReferenceTest("vector3d") {
    init {
        check("plus", vectorWithin(1e-15)) { vector(0) + vector(1) }
        check("minus", vectorWithin(1e-15)) { vector(0) - vector(1) }
        check("cross", vectorWithin(1e-15)) { vector(0) cross vector(1) }
        check("dot", within(1e-15)) { vector(0) dot vector(1) }
        check("angleTo", within(1e-15)) { vector(0).angleTo(vector(1)) }
        check("angleToAbout", within(1e-15)) { vector(0).angleTo(vector(1), planeNormal = vector(2)) }
        check("times", vectorWithin(1e-15)) { vector(0) * double(1) }
        check("dividedBy", vectorWithin(1e-15)) { vector(0) / double(1) }
        check("rotateAround", vectorWithin(1e-15)) { vector(0).rotateAround(axis = vector(1), degrees = double(2)) }
        check("negate", vectorWithin(1e-15)) { -vector(0) }
        check("unit", vectorWithin(1e-15)) { vector(0).unit() }
        check("length", within(1e-15)) { vector(0).length }
        check("toString", exactly) { vector(0).format(int(1)) }
    }
}
