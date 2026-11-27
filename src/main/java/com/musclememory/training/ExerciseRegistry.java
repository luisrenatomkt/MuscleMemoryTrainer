package com.musclememory.training;

import com.musclememory.training.aim.AimExercise;
import com.musclememory.training.aim.AimExercise.Mode;
import com.musclememory.training.combat.CombatExercise;
import com.musclememory.training.movement.MovementExercises;
import com.musclememory.training.reflex.ReflexExercise;
import com.musclememory.training.soup.SoupExercises;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ExerciseRegistry {
    private static final Map<TrainingModule, List<ExerciseInfo>> MAP = new EnumMap<TrainingModule, List<ExerciseInfo>>(TrainingModule.class);

    private ExerciseRegistry() {}

    private static void add(TrainingModule m, String id, String name, String desc, boolean timeBased,
                            Function<TrainingConfig, Exercise> f) {
        List<ExerciseInfo> l = MAP.get(m);
        if (l == null) { l = new ArrayList<ExerciseInfo>(); MAP.put(m, l); }
        l.add(new ExerciseInfo(id, m, name, desc, timeBased, f));
    }

    private static void aim(String id, String name, String desc, boolean time, Mode mode) {
        add(TrainingModule.AIM, id, name, desc, time, c -> new AimExercise(c, mode));
    }

    private static void combat(String id, String name, String desc, boolean time, CombatExercise.Mode mode) {
        add(TrainingModule.COMBAT, id, name, desc, time, c -> new CombatExercise(c, mode));
    }

    private static void reflex(String id, String name, String desc, ReflexExercise.Mode mode) {
        add(TrainingModule.REFLEX, id, name, desc, false, c -> new ReflexExercise(c, mode));
    }

    static {
        TrainingModule mv = TrainingModule.MOVEMENT;
        add(mv, "wtap", "W-Tap", "Com W pressionado: solte e pressione W. Repita no seu ritmo.", false, MovementExercises::wTap);
        add(mv, "stap", "S-Tap", "Solte W, toque S e volte para W.", false, MovementExercises::sTap);
        add(mv, "strafe", "A/D Strafing", "Alterne A e D soltando cada tecla.", false, MovementExercises::strafe);
        add(mv, "wa", "W+A", "Pressione W, depois A; solte A, depois W.", false, MovementExercises::wa);
        add(mv, "wd", "W+D", "Pressione W, depois D; solte D, depois W.", false, MovementExercises::wd);
        add(mv, "dirswitch", "Direction Switching", "Com A pressionado, troque rapidamente para D e volte.", false, MovementExercises::directionSwitch);
        add(mv, "sprint", "Sprint Control", "Sprint ligado, solte/pressione W e solte o sprint.", false, MovementExercises::sprintControl);
        add(mv, "distance", "Distance Control", "Mantenha a distância de um boneco que recua e se aproxima.", true,
                c -> new CombatExercise(c, CombatExercise.Mode.DISTANCE));

        aim("static", "Alvos estáticos", "Acerte alvos que aparecem parados.", false, Mode.STATIC);
        aim("moving", "Alvos móveis", "Acerte alvos em movimento.", false, Mode.MOVING);
        aim("random", "Alvos aleatórios", "Alvos com distância e posição aleatórias.", false, Mode.RANDOM);
        aim("tracking", "Rastreamento", "Mantenha a mira sobre o alvo (por tempo).", true, Mode.TRACKING);
        aim("dirchange", "Mudanças de direção", "Rastreie um alvo que muda de direção de repente (por tempo).", true, Mode.DIRCHANGE);
        aim("precision", "Precisão", "Alvos pequenos, mais tempo para mirar.", false, Mode.PRECISION);
        aim("switch", "Troca de alvos", "Três alvos: acerte apenas o destacado em vermelho.", false, Mode.SWITCH);
        aim("horizontal", "Horizontal", "Alvo oscilando na horizontal.", false, Mode.HORIZONTAL);
        aim("vertical", "Vertical", "Alvo oscilando na vertical.", false, Mode.VERTICAL);

        TrainingModule sp = TrainingModule.SOUP;
        add(sp, "swap", "Troca espada/sopa", "Troque para a sopa e volte para a espada.", false, SoupExercises::swap);
        add(sp, "use", "Uso de sopa", "Sopa, clique direito, volta à espada.", false, SoupExercises::use);
        add(sp, "multi", "Sequência de 3 sopas", "Três sopas em slots consecutivos e retorno à espada.", false, SoupExercises::multi);
        add(sp, "recovery", "Recuperação de vida", "Vida simulada cai; recupere com o número certo de sopas.", false, SoupExercises::recovery);
        add(sp, "recraft", "Recraft manual", "Abra o inventário e faça o recraft de sopa você mesmo.", false, SoupExercises::recraft);
        add(sp, "organize", "Organização de inventário", "Mova sopas do inventário para a hotbar.", false, SoupExercises::organize);

        combat("atkstrafe", "Ataque + strafe", "Ataque o boneco enquanto faz strafe.", false, CombatExercise.Mode.ATK_STRAFE);
        combat("atkswitch", "Ataque + troca de direção", "Troque a direção do strafe a cada golpe.", false, CombatExercise.Mode.ATK_SWITCH);
        combat("sprintctl", "Controle de sprint", "Ataque e faça o W-tap logo após o golpe.", false, CombatExercise.Mode.SPRINT);
        combat("approach", "Aproximação e afastamento", "Controle a distância e ataque dentro da faixa (por tempo).", true, CombatExercise.Mode.APPROACH);
        combat("aimmove", "Mira + movimentação", "Ataque o boneco enquanto se movimenta.", false, CombatExercise.Mode.AIM_MOVE);
        combat("sequence", "Sequência de combate", "Ciclo: golpe com A, golpe com D, golpe com W e W-tap.", false, CombatExercise.Mode.SEQUENCE);

        reflex("stimulus", "Estímulo visual", "Clique assim que o sinal verde aparecer.", ReflexExercise.Mode.STIMULUS);
        reflex("command", "Alternância de comandos", "Aperte o comando indicado o mais rápido possível.", ReflexExercise.Mode.COMMAND);
        reflex("direction", "Mudança de direção", "Pressione a direção indicada no sinal.", ReflexExercise.Mode.DIRECTION);
        reflex("attention", "Atenção (GO/STOP)", "Clique no GO e NÃO clique no STOP.", ReflexExercise.Mode.ATTENTION);
        reflex("aimflash", "Alvo relâmpago", "Alvo surge de repente: reação e precisão separadas.", ReflexExercise.Mode.AIMFLASH);
    }

    public static List<ExerciseInfo> list(TrainingModule m) {
        List<ExerciseInfo> l = MAP.get(m);
        return l == null ? new ArrayList<ExerciseInfo>() : l;
    }
}
