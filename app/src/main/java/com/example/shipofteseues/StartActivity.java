package com.example.shipofteseues;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

public class StartActivity extends AppCompatActivity {
    ImageButton stbtn, endbtn;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.startactivity);

        stbtn = (ImageButton) findViewById(R.id.imageButton);
        endbtn = (ImageButton) findViewById(R.id.imageButton3);

        stbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View vx ) {
                Intent intent = new Intent(getApplicationContext(),
                        MainActivity.class);
                startActivity(intent);
            }
        });
        endbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View vx ) {
                finishAffinity();
            }
        });
    }
}