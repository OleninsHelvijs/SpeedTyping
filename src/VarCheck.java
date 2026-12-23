import java.awt.Color;
import javax.swing.BorderFactory;
import javax.swing.border.Border;

public class VarCheck {

	public static int levelspassed = 0;
	public static int disableCount=0;
	public static Border border = BorderFactory.createDashedBorder(Color.green,12, 1,1,true);
	public static Border border1 = BorderFactory.createDashedBorder(Color.red,12, 1,1,true);
	
	// Best score reached on each level; the total score is their sum, so replaying a level
	// can improve your score for it but never adds points twice.
	public static int[] bestScores = new int[10];

	public VarCheck() {
		
	}

	/** Records a finished level (1-10). Unlocks the next level the first time it is completed. */
	public static void completeLevel(int level, int points) {
		if (levelspassed == level - 1) {
			levelspassed++;
			disableCount = levelspassed;
			if (startUp.Dificulty > 1 && startUp.LifesRemaining < 3) {
				startUp.LifesRemaining++; // finishing a new level gives one life back
			}
		}
		if (points > bestScores[level - 1]) {
			bestScores[level - 1] = points;
		}
		int total = 0;
		for (int best : bestScores) {
			total += best;
		}
		startUp.Score = total;
	}

	/** All lives lost: lock every level again and start over. */
	public static void resetProgress() {
		levelspassed = 0;
		disableCount = 0;
		java.util.Arrays.fill(bestScores, 0);
		startUp.Score = 0;
		startUp.LifesRemaining = 3;
	}
	
	public static void checklevels() {
		if(levelspassed==0) {
			levelCheck.Level1.setBorder(border);
		}
		if(levelspassed==1) {
			levelCheck.Level2.setBorder(border);
		}
		if(levelspassed==2) {
			levelCheck.Level2.setBorder(border);
			levelCheck.Level3.setBorder(border);
		}
		if(levelspassed==3) {
			levelCheck.Level3.setBorder(border);
			levelCheck.Level2.setBorder(border);
			levelCheck.Level4.setBorder(border);
		}
		if(levelspassed==4) {
			levelCheck.Level3.setBorder(border);
			levelCheck.Level2.setBorder(border);
			levelCheck.Level4.setBorder(border);
			levelCheck.Level5.setBorder(border);
		}
		if(levelspassed==5) {
			levelCheck.Level2.setBorder(border);
			levelCheck.Level3.setBorder(border);
			levelCheck.Level4.setBorder(border);
			levelCheck.Level5.setBorder(border);
			levelCheck.Level6.setBorder(border);
		}
		if(levelspassed==6) {
			levelCheck.Level2.setBorder(border);
			levelCheck.Level3.setBorder(border);
			levelCheck.Level4.setBorder(border);
			levelCheck.Level5.setBorder(border);
			levelCheck.Level6.setBorder(border);
			levelCheck.Level7.setBorder(border);
		}
		if(levelspassed==7) {
			levelCheck.Level2.setBorder(border);
			levelCheck.Level3.setBorder(border);
			levelCheck.Level4.setBorder(border);
			levelCheck.Level5.setBorder(border);
			levelCheck.Level6.setBorder(border);
			levelCheck.Level7.setBorder(border);
			levelCheck.Level8.setBorder(border);
		}
		if(levelspassed==8) {
			levelCheck.Level2.setBorder(border);
			levelCheck.Level3.setBorder(border);
			levelCheck.Level4.setBorder(border);
			levelCheck.Level5.setBorder(border);
			levelCheck.Level6.setBorder(border);
			levelCheck.Level7.setBorder(border);
			levelCheck.Level8.setBorder(border);
			levelCheck.Level9.setBorder(border);
		}
		if(levelspassed>=9) {
			levelCheck.Level2.setBorder(border);
			levelCheck.Level3.setBorder(border);
			levelCheck.Level4.setBorder(border);
			levelCheck.Level5.setBorder(border);
			levelCheck.Level6.setBorder(border);
			levelCheck.Level7.setBorder(border);
			levelCheck.Level8.setBorder(border);
			levelCheck.Level9.setBorder(border);
			levelCheck.Level10.setBorder(border);
		}
	}
}
