package com.example.aiflashcard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class FlashcardAdapter extends RecyclerView.Adapter<FlashcardAdapter.CardViewHolder> {

    private List<Flashcard> flashcards;

    public FlashcardAdapter(List<Flashcard> flashcards) {
        this.flashcards = flashcards;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.flashcard_item, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        Flashcard card = flashcards.get(position);
        holder.tvQuestion.setText(card.getQuestion());
        holder.tvAnswer.setText(card.getAnswer());
    }

    @Override
    public int getItemCount() {
        return flashcards.size();
    }

    class CardViewHolder extends RecyclerView.ViewHolder {

        LinearLayout frontSide, backSide;
        TextView tvQuestion, tvAnswer;

        boolean showingFront = true;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);

            frontSide = itemView.findViewById(R.id.frontSide);
            backSide = itemView.findViewById(R.id.backSide);

            tvQuestion = itemView.findViewById(R.id.tvQuestion);
            tvAnswer = itemView.findViewById(R.id.tvAnswer);

            // Default: show front
            frontSide.setVisibility(View.VISIBLE);
            backSide.setVisibility(View.GONE);

            itemView.setOnClickListener(v -> toggleCard());
        }

        private void toggleCard() {
            if (showingFront) {
                frontSide.setVisibility(View.GONE);
                backSide.setVisibility(View.VISIBLE);
            } else {
                backSide.setVisibility(View.GONE);
                frontSide.setVisibility(View.VISIBLE);
            }

            showingFront = !showingFront;
        }
    }
}
