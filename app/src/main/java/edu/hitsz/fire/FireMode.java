package edu.hitsz.fire;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

import java.util.List;

public interface FireMode {

    List<BaseBullet> shoot(AbstractAircraft aircraft);

}
