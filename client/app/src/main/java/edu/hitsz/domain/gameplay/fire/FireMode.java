package edu.hitsz.domain.gameplay.fire;

import edu.hitsz.domain.gameplay.entity.AbstractAircraft;
import edu.hitsz.domain.gameplay.entity.bullet.BaseBullet;

import java.util.List;

public interface FireMode {

    List<BaseBullet> shoot(AbstractAircraft aircraft);

}
