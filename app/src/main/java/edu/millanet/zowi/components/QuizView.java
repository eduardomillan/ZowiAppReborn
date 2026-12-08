package edu.millanet.zowi.components;

import android.content.Context;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import edu.millanet.zowi.R;
import edu.millanet.zowi.components.makerboxdialogs.MakerBox;
import edu.millanet.zowi.models.viewmodels.ProjectViewModel;
import edu.millanet.zowi.utils.ResourceResolver;
import java.util.ArrayList;

/* JADX INFO: loaded from: classes.dex */
public class QuizView extends FrameLayout {
    private Context context;
    private QuizEventListener quizEventListener;
    private NonSwipeableViewPager viewpager;
    private final Handler handler = new Handler();
    private boolean answering = false;

    /** Pausa para que se vea si la respuesta es correcta o no antes de seguir. */
    private static final long FEEDBACK_MILLIS = 600L;
    private static final int ANSWER_RIGHT_COLOR = 0xFFC8E6C9;
    private static final int ANSWER_WRONG_COLOR = 0xFFFFCDD2;

    public interface QuizEventListener {
        void onError(int i, int i2);

        void onQuizComplete();

        void onSuccess(int i, int i2);

        /** Respuesta correcta: quien escucha avisa al usuario y llama a proceed para seguir. */
        void onCorrectAnswer(Runnable proceed);
    }

    public QuizView(Context context) {
        super(context);
        init(context, null, 0);
    }

    public QuizView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs, 0);
    }

    public QuizView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs, defStyleAttr);
    }

    public void configureQuizQuestions(final ArrayList<ProjectViewModel.TestQuestionViewModel> testQuestions) {
        for (ProjectViewModel.TestQuestionViewModel testQuestion : testQuestions) {
            View questionView = LayoutInflater.from(this.context).inflate(R.layout.quiz_question_view, (ViewGroup) null);
            MakerBox makerBox = (MakerBox) questionView.findViewById(R.id.quiz_question_makerbox);
            TextView questionTextView = (TextView) makerBox.findViewById(R.id.quiz_question_title_textview);
            questionTextView.setText(ResourceResolver.getStringByResourceId(testQuestion.questionResourceId, getResources(), this.context.getPackageName()));
            LinearLayout answersLinearLayout = (LinearLayout) makerBox.findViewById(R.id.quiz_question_answers_linearlayout);
            int answerIndex = 0;
            for (ProjectViewModel.TestAnswerViewModel testAnswer : testQuestion.answers) {
                View answerView = LayoutInflater.from(this.context).inflate(R.layout.quiz_answer_row_view, (ViewGroup) null);
                if (answerIndex % 2 == 0) {
                    answerView.setBackgroundColor(ResourceResolver.getColorByResourceId("maker_box_odd_row_background", this.context));
                } else {
                    answerView.setBackgroundColor(ResourceResolver.getColorByResourceId("maker_box_even_row_background", this.context));
                }
                View answerRowView = answerView.findViewById(R.id.quiz_answer_row);
                TextView answerTextView = (TextView) answerView.findViewById(R.id.quiz_answer_row_textview);
                answerTextView.setText(ResourceResolver.getStringByResourceId(testAnswer.answerResourceId, getResources(), this.context.getPackageName()));
                ImageButton answerButton = (ImageButton) answerView.findViewById(R.id.quiz_answer_row_button);
                AnswerRowViewClickListener answerRowViewClickListener = new AnswerRowViewClickListener(testQuestion, testQuestions, testAnswer, answerView);
                answerRowView.setOnClickListener(answerRowViewClickListener);
                if (answerButton != null) {
                    answerButton.setOnClickListener(answerRowViewClickListener);
                }
                answerIndex++;
                answersLinearLayout.addView(answerView);
            }
            this.viewpager.addView(questionView);
        }
        PagerAdapter pagerAdapter = new PagerAdapter() { // from class: edu.millanet.zowi.components.QuizView.1
            @Override // androidx.viewpager.widget.PagerAdapter
            public int getCount() {
                return testQuestions.size();
            }

            @Override // androidx.viewpager.widget.PagerAdapter
            public boolean isViewFromObject(View view, Object object) {
                return view == ((View) object);
            }

            @Override // androidx.viewpager.widget.PagerAdapter
            public Object instantiateItem(ViewGroup container, int position) {
                return QuizView.this.viewpager.getChildAt(position);
            }

            @Override // androidx.viewpager.widget.PagerAdapter
            public void destroyItem(ViewGroup container, int position, Object object) {
                ((ViewPager) container).removeView((View) object);
            }
        };
        this.viewpager.setAdapter(pagerAdapter);
    }

    public void setQuizEventListener(QuizEventListener quizEventListener) {
        this.quizEventListener = quizEventListener;
    }

    private void init(Context context, AttributeSet attrs, int defStyle) {
        this.context = context;
        LayoutInflater.from(context).inflate(R.layout.component_quiz_view, (ViewGroup) this, true);
        this.viewpager = (NonSwipeableViewPager) findViewById(R.id.component_quiz_view_pager);
    }

    private class AnswerRowViewClickListener implements View.OnClickListener {
        private final ProjectViewModel.TestAnswerViewModel testAnswer;
        private final ProjectViewModel.TestQuestionViewModel testQuestion;
        private final ArrayList<ProjectViewModel.TestQuestionViewModel> testQuestions;
        private final View rowView;

        public AnswerRowViewClickListener(ProjectViewModel.TestQuestionViewModel testQuestion, ArrayList<ProjectViewModel.TestQuestionViewModel> testQuestions, ProjectViewModel.TestAnswerViewModel testAnswer, View rowView) {
            this.testQuestion = testQuestion;
            this.testQuestions = testQuestions;
            this.testAnswer = testAnswer;
            this.rowView = rowView;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            if (QuizView.this.answering) {
                return;
            }
            QuizView.this.answering = true;
            final int index = this.testQuestions.indexOf(this.testQuestion);
            final int total = this.testQuestions.size();
            final boolean correct = this.testAnswer.isCorrect;
            this.rowView.setBackgroundColor(correct ? ANSWER_RIGHT_COLOR : ANSWER_WRONG_COLOR);
            QuizView.this.handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    QuizView.this.answering = false;
                    if (QuizView.this.quizEventListener == null) {
                        return;
                    }
                    if (!correct) {
                        QuizView.this.quizEventListener.onError(index + 1, total);
                        return;
                    }
                    Runnable proceed = new Runnable() {
                        @Override
                        public void run() {
                            QuizView.this.viewpager.setCurrentItem(QuizView.this.viewpager.getCurrentItem() + 1);
                            QuizView.this.quizEventListener.onSuccess(index + 1, total);
                            if (index == total - 1) {
                                QuizView.this.quizEventListener.onQuizComplete();
                            }
                        }
                    };
                    QuizView.this.quizEventListener.onCorrectAnswer(proceed);
                }
            }, FEEDBACK_MILLIS);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        this.handler.removeCallbacksAndMessages(null);
        super.onDetachedFromWindow();
    }
}
